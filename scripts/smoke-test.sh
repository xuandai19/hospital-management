#!/usr/bin/env bash
# Smoke test + luồng nghiệp vụ đầu-cuối qua API Gateway.
# Env: JWT_SECRET (bắt buộc), GATEWAY_URL (mặc định http://localhost:8080), SMOKE_E2E=false để chỉ đọc.
# Cần: curl, jq, openssl.
set -euo pipefail

BASE="${GATEWAY_URL:-http://localhost:8080}"
DIR="$(cd "$(dirname "$0")" && pwd)"
CID="smoke-$(date +%s)"
BODY="$(mktemp)"
trap 'rm -f "$BODY"' EXIT

ADMIN="$(bash "$DIR/gen-token.sh" ADMIN)"
DOCTOR="$(bash "$DIR/gen-token.sh" DOCTOR)"

# call METHOD PATH TOKEN [JSON] [HEADER] -> in ra HTTP status, body nằm trong $BODY
call() {
  local args=(-sS --max-time 30 -o "$BODY" -w '%{http_code}' -X "$1" "$BASE$2" -H "X-Correlation-Id: $CID")
  if [ -n "${3:-}" ]; then args+=(-H "Authorization: Bearer $3"); fi
  if [ -n "${4:-}" ]; then args+=(-H 'Content-Type: application/json' -d "$4"); fi
  if [ -n "${5:-}" ]; then args+=(-H "$5"); fi
  curl "${args[@]}"
}

expect() {
  local want="$1" got
  shift
  got="$(call "$@")"
  if [ "$got" != "$want" ]; then
    echo "FAIL $1 $2 -> $got (mong đợi $want): $(cat "$BODY")" >&2
    exit 1
  fi
  echo "ok   $got $1 $2"
}

field() { jq -r "$1" "$BODY"; }

# wait_for PATH JQ_CONDITION: chờ xử lý bất đồng bộ (tối đa ~30 giây)
wait_for() {
  for _ in $(seq 1 30); do
    if [ "$(call GET "$1" "$ADMIN")" = 200 ] && jq -e "$2" "$BODY" >/dev/null; then
      echo "ok   eventual $1 :: $2"
      return 0
    fi
    sleep 1
  done
  echo "FAIL hết thời gian chờ $1 :: $2 -> $(cat "$BODY")" >&2
  exit 1
}

echo "== Smoke ($BASE, correlationId=$CID)"
expect 401 GET /api/patients ""
expect 200 GET /api/doctors "$ADMIN"
DOCTOR_ID="$(field '.[0].id')"
expect 200 GET "/api/patients?size=1" "$ADMIN"
expect 200 GET "/api/appointments?size=1" "$ADMIN"
expect 200 GET "/api/examinations?size=1" "$ADMIN"
expect 200 GET "/api/billings?size=1" "$ADMIN"
expect 200 GET "/api/notifications?size=1" "$ADMIN"

if [ "${SMOKE_E2E:-true}" != true ]; then
  echo "SMOKE PASSED (read-only)"
  exit 0
fi

echo "== E2E"
phone="09$(printf '%08d' $(((($(date +%s) * 7) + RANDOM) % 100000000)))"
expect 201 POST /api/patients "$ADMIN" \
  "{\"fullName\":\"Smoke Test\",\"dateOfBirth\":\"1990-01-01\",\"gender\":\"OTHER\",\"phone\":\"$phone\"}"
PATIENT_ID="$(field .id)"

# Tự tạo slot riêng ở tương lai xa để không tiêu thụ slot demo.
new_slot() {
  local start status
  for _ in 1 2 3 4 5; do
    start=$(($(date +%s) + (90 + RANDOM % 600) * 86400 + (RANDOM % 1440) * 60))
    status="$(call POST "/api/doctors/$DOCTOR_ID/slots" "$ADMIN" \
      "{\"startTime\":\"$(date -u -d "@$start" +%FT%TZ)\",\"endTime\":\"$(date -u -d "@$((start + 1800))" +%FT%TZ)\"}")"
    if [ "$status" = 201 ]; then
      SLOT_ID="$(field .id)"
      return 0
    fi
  done
  echo "FAIL không tạo được slot: $(cat "$BODY")" >&2
  exit 1
}

new_slot
KEY="smoke-$(date +%s)-$RANDOM"
BOOKING="{\"patientId\":$PATIENT_ID,\"slotId\":$SLOT_ID}"
expect 201 POST /api/appointments "$ADMIN" "$BOOKING" "Idempotency-Key: $KEY"
APPOINTMENT_ID="$(field .id)"
expect 200 POST /api/appointments "$ADMIN" "$BOOKING" "Idempotency-Key: $KEY"
[ "$(field .id)" = "$APPOINTMENT_ID" ] || { echo "FAIL idempotency trả id khác" >&2; exit 1; }
expect 422 POST /api/appointments "$ADMIN" "{\"patientId\":$PATIENT_ID,\"slotId\":$SLOT_ID,\"note\":\"khac\"}" "Idempotency-Key: $KEY"
expect 409 POST /api/appointments "$ADMIN" "$BOOKING" "Idempotency-Key: $KEY-other"
expect 409 POST /api/examinations "$DOCTOR" "{\"appointmentId\":$APPOINTMENT_ID,\"diagnosis\":\"demo\"}"
expect 200 PUT "/api/appointments/$APPOINTMENT_ID/confirm" "$ADMIN"
expect 201 POST /api/examinations "$DOCTOR" "{\"appointmentId\":$APPOINTMENT_ID,\"diagnosis\":\"Kết quả mô phỏng\"}"
expect 200 POST /api/examinations "$DOCTOR" "{\"appointmentId\":$APPOINTMENT_ID,\"diagnosis\":\"Kết quả mô phỏng\"}"

wait_for "/api/billings?patientId=$PATIENT_ID" '.total == 1'
INVOICE_ID="$(field '.items[0].id')"
wait_for "/api/appointments/$APPOINTMENT_ID" '.status == "COMPLETED"'
expect 200 POST "/api/billings/$INVOICE_ID/pay" "$ADMIN" "" "Idempotency-Key: pay-$KEY"
expect 200 POST "/api/billings/$INVOICE_ID/pay" "$ADMIN" "" "Idempotency-Key: pay-$KEY"
expect 409 POST "/api/billings/$INVOICE_ID/pay" "$ADMIN" "" "Idempotency-Key: pay-$KEY-other"
wait_for "/api/notifications?patientId=$PATIENT_ID" '.total == 4'

echo "== Đổi lịch và huỷ lịch"
new_slot
FIRST_SLOT="$SLOT_ID"
expect 201 POST /api/appointments "$ADMIN" "{\"patientId\":$PATIENT_ID,\"slotId\":$FIRST_SLOT}" "Idempotency-Key: $KEY-2"
SECOND_APPOINTMENT="$(field .id)"
new_slot
expect 200 PUT "/api/appointments/$SECOND_APPOINTMENT/reschedule" "$ADMIN" "{\"slotId\":$SLOT_ID}"
expect 200 PUT "/api/appointments/$SECOND_APPOINTMENT/cancel" "$ADMIN"
expect 409 PUT "/api/appointments/$SECOND_APPOINTMENT/confirm" "$ADMIN"
# Slot cũ và slot mới đều phải được nhả (qua hàng đợi): đặt lại được.
sleep 3
expect 201 POST /api/appointments "$ADMIN" "{\"patientId\":$PATIENT_ID,\"slotId\":$FIRST_SLOT}" "Idempotency-Key: $KEY-3"
expect 201 POST /api/appointments "$ADMIN" "{\"patientId\":$PATIENT_ID,\"slotId\":$SLOT_ID}" "Idempotency-Key: $KEY-4"

echo "== Phân quyền theo dữ liệu"
SELF="$(bash "$DIR/gen-token.sh" PATIENT "$PATIENT_ID")"
expect 200 GET "/api/patients/$PATIENT_ID" "$SELF"
expect 403 GET "/api/patients/1" "$SELF"
expect 403 GET "/api/appointments?patientId=1" "$SELF"
expect 403 GET "/api/patients" "$SELF"

echo "SMOKE PASSED"
