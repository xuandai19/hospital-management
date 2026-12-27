# Runbook: sự cố và rollback

Trên VPS (`cd /opt/hospital`), nạp biến trước:

```bash
set -a; . ./.env; set +a
export IMAGE_TAG=$(cat .current_tag)
apps()  { docker compose --env-file .env -f infra/docker-compose.apps.yml "$@"; }
infra() { docker compose --env-file .env -f infra/docker-compose.infra.yml "$@"; }
```

## Chẩn đoán nhanh
1. `apps ps; infra ps; docker stats --no-stream; df -h; free -m`
2. Grafana *Tổng quan*: service nào DOWN, 5xx, latency.
3. Kibana: `level:"ERROR"`, lấy `correlationId`, rồi lọc theo id đó để thấy toàn bộ đường đi.
4. Log trực tiếp: `apps logs --tail 100 <service>`

## Service down (diễn tập bắt buộc)
1. Gây lỗi: `apps stop doctor-service`
2. Quan sát: sau 1–2 phút cảnh báo `ServiceDown` chuyển FIRING; đặt lịch trả 503; log appointment có `Dependency call failed`; sau vài lần circuit breaker mở và từ chối nhanh.
3. Khôi phục: `apps start doctor-service`, chờ healthy. Cảnh báo tự tắt, circuit breaker đóng lại sau khoảng 10 giây.
4. Kiểm chứng: `bash scripts/smoke-test.sh`

## RabbitMQ ngừng
API đặt/huỷ lịch vẫn nhận yêu cầu; sự kiện nằm trong `outbox_events` và được gửi khi broker trở lại. Kiểm tra:

```bash
infra exec postgres psql -U postgres -d appointment_db -c "select count(*) from outbox_events where published_at is null"
```

## Cảnh báo DeadLetterNotEmpty
1. Mở RabbitMQ UI (tunnel cổng 15672), queue `*.dlq`, *Get messages* để xem nội dung.
2. Tìm lỗi trong log theo `correlationId` của bản tin.
3. Sửa và deploy, sau đó *Move messages* về queue gốc (cần bật plugin shovel) hoặc publish lại. Consumer idempotent nên gửi lại an toàn.

## Rollback

**Tự động:** `deploy.sh` rollback khi một service không healthy trong 420s hoặc smoke test lỗi hai lần.

**Qua GitHub:** Actions → CD → *Run workflow* trên `main`, nhập `rollback_tag` = `sha-<commit>` hoặc `release-<số>`.

**Trên VPS:** `GHCR_OWNER=<owner> bash scripts/deploy.sh $(cat .previous_tag)` (image bản trước được giữ lại trên đĩa; nếu cần pull lại thì `docker login ghcr.io`).

**Diễn tập phiên bản lỗi:** Actions → CD → *Run workflow*, để trống `rollback_tag`, chọn `inject_fault = appointment-service`. Kết quả mong đợi: service báo `DOWN`, job deploy đỏ, log có `ROLLBACK OK`, `.current_tag` giữ nguyên. Lần deploy đầu tiên chưa có bản trước để quay về, nên cần deploy thành công ít nhất một lần.

Rollback không đảo migration DB. Migration mới phải tương thích ngược (thêm cột trước, xoá ở bản sau).

## Sự cố thường gặp

| Triệu chứng | Xử lý |
| --- | --- |
| Elasticsearch thoát ngay | `sysctl vm.max_map_count` phải ≥ 262144 |
| Kibana bị OOMKilled / mãi không lên | `KIBANA_MEM_LIMIT=768m`, `CPU_KIBANA=0.5`, hoặc tắt khi không demo: `infra stop kibana` |
| Đĩa đầy, ES chuyển read-only | Xoá index cũ, `docker image prune -a` (giữ tag hiện tại và trước) |
| Đổi mật khẩu DB trong `.env` không có tác dụng | Script init chỉ chạy khi volume trống; dùng `ALTER ROLE ... PASSWORD` |

## Sao lưu
```bash
infra exec -T postgres pg_dumpall -U postgres | gzip > backup-$(date +%F).sql.gz
```
