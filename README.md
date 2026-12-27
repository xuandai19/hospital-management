# Hospital Management System

Hệ thống quản lý lịch khám và quy trình khám **mô phỏng**: Java 21, Spring Boot 3.5, Gradle multi-module (monorepo), PostgreSQL, RabbitMQ, Docker Compose, GitHub Actions, GHCR, Prometheus/Grafana, EFK.

> Chỉ dùng dữ liệu giả lập. Không nhập hồ sơ sức khoẻ thật.

Tài liệu: [Kiến trúc](docs/architecture.md) · [API & phân quyền](docs/api.md) · [Vận hành, sự cố, rollback](docs/runbook-incident-rollback.md) · [Đối chiếu thang điểm](docs/rubric-checklist.md) · [Quy tắc đóng góp](CONTRIBUTING.md)

**Vì sao monorepo:** một PR thay đổi được cả hợp đồng sự kiện lẫn service dùng nó; một bộ CI/CD; thư viện dùng chung không cần publish riêng.

## Cấu trúc

```
common-observability/   Correlation ID, log JSON, lỗi chuẩn, outbox, idempotent consumer, topology RabbitMQ
api-gateway/            Spring Cloud Gateway MVC, JWT/RBAC
patient-service/ doctor-service/ appointment-service/
examination-service/ billing-service/ notification-service/
infra/                  docker-compose.infra.yml, docker-compose.apps.yml, cấu hình quan sát
scripts/                deploy, smoke test, sinh JWT, cài VPS
.github/workflows/      ci.yml, cd.yml
```

## Đẩy lên GitHub lần đầu

```bash
git init -b main && git add .
git update-index --chmod=+x gradlew scripts/*.sh infra/postgres/init-db.sh   # quan trọng nếu dùng Windows
git commit -m "chore: initial hospital management system"
```

## Chạy local

Cần Docker + Compose v2, RAM trống khoảng 6 GB. Trên Linux (hoặc WSL2) đặt `sudo sysctl -w vm.max_map_count=262144`.

```bash
cp .env.example .env          # đổi mọi giá trị change-me; openssl rand -hex 24
docker compose --env-file .env -f infra/docker-compose.infra.yml up -d
docker compose --env-file .env -f infra/docker-compose.apps.yml up -d --build
set -a; . ./.env; set +a
bash scripts/smoke-test.sh    # cần curl, jq, openssl
```

Build image lần đầu khá lâu: các image dùng chung cache Gradle nên được build lần lượt.

Trên laptop có thể nới CPU trong `.env` (`CPU_PATIENT=1`, ...) để JVM khởi động nhanh hơn.

Gọi API:

```bash
TOKEN=$(bash scripts/gen-token.sh ADMIN)
curl -H "Authorization: Bearer $TOKEN" -H "X-Correlation-Id: demo-001" http://localhost:8080/api/doctors
```

Gradle:

```bash
./gradlew test aggregateTestReport          # unit test, không cần Docker
./gradlew check                             # thêm integration test (cần Docker), checkstyle, JaCoCo
./gradlew :appointment-service:bootJar
./gradlew build -x test -x integrationTest
```

## Luồng nghiệp vụ và độ tin cậy

1. Tìm bác sĩ và slot trống → đặt lịch (`Idempotency-Key`) → xác nhận.
2. Bác sĩ ghi kết quả khám → sự kiện `examination.completed` → lịch chuyển `COMPLETED`, sinh hoá đơn, gửi thông báo.

| Rủi ro | Cách xử lý |
| --- | --- |
| Đặt trùng lịch | `UPDATE` có điều kiện khi giữ slot; unique index một phần trong `appointment_db`; optimistic lock |
| Gửi lặp | `Idempotency-Key` (đặt lịch, thanh toán); bảng `processed_events` ở consumer |
| Mất sự kiện | Transactional outbox + publisher confirm; queue bền; DLQ |
| Service phụ thuộc chậm/chết | Timeout, retry 3 lần có backoff, circuit breaker, trả 503 |
| Lộ dữ liệu | RBAC ở gateway; PATIENT chỉ thấy dữ liệu của mình; chỉ gateway publish cổng |
| Log chứa thông tin nhạy cảm | Không log body; sự kiện không mang chẩn đoán |

## Ngân sách VPS 2 vCPU / 6 GB / 40 GB

| Thành phần | RAM limit | Xmx | CPU | RSS đo thử* |
| --- | ---: | ---: | ---: | ---: |
| PostgreSQL | 512 | | 0.25 | |
| RabbitMQ | 320 | | 0.15 | |
| Elasticsearch | 1280 | 640 | 0.35 | |
| Kibana | 512 | | 0.15 | |
| Fluent Bit / Prometheus / Grafana | 96 / 256 / 192 | | 0.05 / 0.10 / 0.05 | |
| api-gateway | 384 | 256 | 0.15 | 153 |
| patient | 320 | 192 | 0.15 | 217 |
| doctor | 320 | 192 | 0.15 | 254 |
| appointment | 384 | 256 | 0.20 | 262 |
| examination | 320 | 192 | 0.15 | 256 |
| billing | 320 | 192 | 0.15 | 227 |
| notification | 288 | 192 | 0.10 | 227 |
| **Tổng** | **5504 / 5632 MB** | | **2.15** | |

\* RSS (MB) đo trên JVM chạy trực tiếp sau một lượt smoke test, **chưa có** Flyway, Prometheus registry và Spring Cloud Gateway, không phải đo trong container dưới tải. Hãy đo lại bằng `docker stats`.

Lưu ý:
- Chỉ còn khoảng 128 MB dự phòng, vì vậy cần swap (script `setup-vps.sh` tạo 4 GB).
- Tổng CPU limit 2.15 lớn hơn 2 vCPU. Đây là trần, không phải phần giữ chỗ, nên vẫn chạy được.
- CPU 0.10–0.20 làm JVM khởi động chậm, nên healthcheck để `start_period` 300s.
- Kibana 512 MB là mức sát; nếu bị OOM, đặt `KIBANA_MEM_LIMIT=768m` và chấp nhận dựa thêm vào swap.
- Đĩa: log ES xoá sau 7 ngày, Prometheus 7 ngày hoặc 1 GB, log container 3 × 10 MB, deploy chỉ giữ image hiện tại và bản trước.

## Giám sát và log

Cổng quản trị chỉ bind `127.0.0.1`. Trên VPS dùng SSH tunnel:

```bash
ssh -L 3000:127.0.0.1:3000 -L 5601:127.0.0.1:5601 -L 9090:127.0.0.1:9090 deploy@<VPS>
```

- Grafana `http://localhost:3000` (user `admin`): thư mục *Hospital*, dashboard *Tổng quan* và *Theo service*.
- Prometheus `http://localhost:9090/alerts`: ServiceDown, HighErrorRate, HighLatencyP95, JvmHeapHigh, DeadLetterNotEmpty. Không chạy Alertmanager để tiết kiệm RAM.
- Kibana `http://localhost:5601`: chạy `bash scripts/setup-kibana.sh` một lần, rồi tìm `correlationId : "demo-001"`, `service : "billing-service"`, `level : "ERROR"`.

## CI/CD

| Sự kiện | Việc chạy |
| --- | --- |
| PR vào `main`/`develop`, push `develop` | `ci.yml`: test, checkstyle, JaCoCo, build 7 image, Trivy |
| Push `main` | `cd.yml`: gọi CI → build + Trivy gate → push GHCR (`sha-<commit>`, `release-<run>`) → deploy → health + smoke → tự rollback |
| *Run workflow* của CD | Rollback về tag chỉ định, hoặc demo lỗi với `inject_fault` |

Thiết lập một lần:

1. VPS: `sudo bash scripts/setup-vps.sh`, thêm public key cho user `deploy`, tạo `/opt/hospital/.env` từ `.env.example` (`chmod 600`).
2. GitHub → Settings → Environments → `production` (nên bật required reviewers).
3. Secrets: `VPS_HOST`, `VPS_USER` (`deploy`), `VPS_SSH_KEY` (private key), `VPS_KNOWN_HOSTS` (kết quả `ssh-keyscan <VPS>`, đối chiếu fingerprint).
4. Bật branch protection cho `main`: bắt buộc PR, review và check CI.

## Phiên bản và bảo mật

- Spring Boot **3.5 đã hết hỗ trợ OSS từ 30/06/2026** (3.5.16 là bản vá OSS cuối), Spring Cloud 2025.0.3 cũng là bản cuối nhánh. Đề bài yêu cầu 3.x nên dự án giữ 3.5; hệ thống thật nên lên 4.x.
- Vì thế Trivy chỉ chặn CRITICAL có bản vá; HIGH được xuất báo cáo để xem xét. Nếu gate chặn vì lỗi của thư viện, hãy nâng riêng phiên bản đó (`ext['tomcat.version'] = '...'`).
- Action Trivy được ghim theo commit SHA do sự cố chuỗi cung ứng tháng 03/2026.
- Demo dùng JWT HS256 tự ký bằng `JWT_SECRET`, chưa có identity provider, TLS. Muốn public thật cần HTTPS và OIDC.

## Giới hạn đã biết

- Một replica mỗi service: deploy có vài phút gián đoạn từng phần.
- Rollback đổi **image**, không đảo migration DB và không lùi file Compose. Migration phải tương thích ngược.
- Sự kiện là eventual consistency: slot được nhả sau khi huỷ lịch khoảng 1–2 giây.
- Nếu `doctor-service` chết đúng lúc đã giữ slot nhưng chưa trả lời, slot có thể bị giữ cho tới khi client gửi lại cùng `Idempotency-Key`. Chưa có job đối soát.
