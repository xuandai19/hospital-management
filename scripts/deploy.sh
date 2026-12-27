#!/usr/bin/env bash
# Chạy TRÊN VPS:  GHCR_OWNER=<owner> scripts/deploy.sh <sha-...|release-N>
# Triển khai từng service, chờ healthy, smoke test; lỗi thì tự quay về tag đang chạy trước đó.
set -euo pipefail

TAG="${1:?Usage: deploy.sh <tag>}"
APP_DIR="${APP_DIR:-/opt/hospital}"
FAULT_SERVICE="${INJECT_FAULT:-none}"
OWNER_FROM_CALLER="${GHCR_OWNER:-}"
cd "$APP_DIR"

[ -f .env ] || { echo "Thiếu $APP_DIR/.env (tạo từ .env.example)" >&2; exit 1; }
set -a
# shellcheck disable=SC1091
. ./.env
set +a
export GHCR_OWNER="${OWNER_FROM_CALLER:-${GHCR_OWNER:?Thiếu GHCR_OWNER}}"

SERVICES=(patient-service doctor-service appointment-service examination-service
  billing-service notification-service api-gateway)

infra() { docker compose --env-file .env -f infra/docker-compose.infra.yml "$@"; }
apps() { docker compose --env-file .env -f infra/docker-compose.apps.yml "$@"; }

# roll_out TAG FAULT_SERVICE
roll_out() {
  local tag="$1" fault="$2" service name
  echo "== Triển khai $tag"
  IMAGE_TAG="$tag" apps pull --quiet || return 1
  for service in "${SERVICES[@]}"; do
    name="${service%-service}"
    name="FAULT_${name^^}"
    name="${name//-/_}"
    if [ "$service" = "$fault" ]; then
      export "$name=true"
    else
      export "$name=false"
    fi
    # Tuần tự từng service để 7 JVM không tranh 2 vCPU cùng lúc.
    IMAGE_TAG="$tag" apps up -d --no-deps --no-build --wait --wait-timeout 420 "$service" || return 1
  done
}

smoke() {
  export GATEWAY_URL="http://localhost:${GATEWAY_PORT:-8080}"
  bash ./scripts/smoke-test.sh && return 0
  echo "Smoke test lỗi, thử lại sau 30 giây (JVM có thể chưa ấm)"
  sleep 30
  bash ./scripts/smoke-test.sh
}

infra up -d --wait --wait-timeout 300 postgres rabbitmq
# Quan sát (EFK, Prometheus, Grafana) không được phép chặn việc phát hành ứng dụng.
infra up -d || echo "CẢNH BÁO: stack quan sát chưa khởi động đầy đủ"

PREVIOUS="$(cat .current_tag 2>/dev/null || true)"

if roll_out "$TAG" "$FAULT_SERVICE" && smoke; then
  if [ -n "$PREVIOUS" ] && [ "$PREVIOUS" != "$TAG" ]; then
    echo "$PREVIOUS" > .previous_tag
  fi
  echo "$TAG" > .current_tag
  # Giữ image của bản hiện tại và bản trước để rollback nhanh, xoá phần còn lại (đĩa 40 GB).
  docker images "ghcr.io/${GHCR_OWNER}/hospital-*" --format '{{.Repository}}:{{.Tag}}' \
    | grep -v -e ":${TAG}\$" -e ":${PREVIOUS:-$TAG}\$" \
    | xargs -r docker rmi > /dev/null 2>&1 || true
  docker image prune -f > /dev/null
  echo "DEPLOY OK: $TAG"
  exit 0
fi

echo "DEPLOY FAILED: $TAG" >&2
IMAGE_TAG="$TAG" apps ps >&2 || true
IMAGE_TAG="$TAG" apps logs --tail 40 >&2 || true

if [ -z "$PREVIOUS" ]; then
  echo "Chưa có phiên bản trước để rollback" >&2
  exit 1
fi
echo "== ROLLBACK về $PREVIOUS"
if roll_out "$PREVIOUS" none && smoke; then
  echo "ROLLBACK OK: $PREVIOUS"
else
  echo "ROLLBACK FAILED: cần xử lý tay theo docs/runbook-incident-rollback.md" >&2
fi
exit 1
