# Đối chiếu thang điểm

Cột *Cần làm thêm* là minh chứng chỉ tạo được khi chạy trên GitHub/VPS của bạn.

| Hạng mục (điểm) | Có trong repo | Cần làm thêm |
| --- | --- | --- |
| Kiến trúc (10) | `docs/architecture.md`: ranh giới dữ liệu, sự kiện, sequence | Giải thích khi bảo vệ |
| Chức năng (10) | 6 service; lỗi nghiệp vụ; `scripts/smoke-test.sh` | Ảnh chụp smoke test chạy qua gateway |
| Docker/Compose (10) | `Dockerfile` multi-stage non-root; 2 file Compose, network, volume, healthcheck, limit | `docker compose ps`, `docker stats` |
| CI (10) | `ci.yml` | PR xanh; một PR cố ý làm hỏng test bị chặn |
| CD (15) | `cd.yml`, `deploy.sh` | Image trên GHCR, log deploy, log rollback |
| Monitoring (10) | Prometheus, 2 dashboard, 5 alert | Ảnh dashboard khi có tải, alert FIRING |
| Logging (10) | Log JSON, Fluent Bit, ILM | Kibana lọc theo `correlationId` |
| Test/Security/Resilience (10) | Unit + integration test, Trivy, outbox, retry, DLQ | Test report và báo cáo Trivy từ artifact |
| Tài liệu (5) | README, docs | Cập nhật link repo/GHCR |
| Demo (10) | Kịch bản bên dưới | Tập trước trên VPS |

## Kịch bản demo (mục 8 đề cương)
1. **CI chặn lỗi:** tạo nhánh, sửa `AppointmentTest` cho sai, mở PR, check đỏ; sửa lại, check xanh.
2. **Merge → deploy:** merge vào `main`, chỉ ra tag `sha-...` trên GHCR và log deploy.
3. **Metrics:** chạy `smoke-test.sh` vài lần, xem request rate trên Grafana.
4. **Correlation ID:** lấy `correlationId=smoke-...` in ở đầu smoke test, lọc trên Kibana.
5. **Service down:** theo runbook.
6. **Rollback:** CD với `inject_fault`.
