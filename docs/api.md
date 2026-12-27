# API (qua gateway, cổng 8080)

Mọi request cần `Authorization: Bearer <JWT>`. Sinh token: `bash scripts/gen-token.sh ADMIN|RECEPTIONIST|DOCTOR|PATIENT [patientId]`.
`X-Correlation-Id` tuỳ chọn; gateway tự sinh nếu thiếu và trả lại trong response.

| Method & path | Ghi chú | ADMIN | RECEPTIONIST | DOCTOR | PATIENT |
| --- | --- | :-: | :-: | :-: | :-: |
| `GET /api/patients` | `page`, `size` | ✓ | ✓ | ✓ | |
| `GET /api/patients/{id}` | | ✓ | ✓ | ✓ | của mình |
| `POST/PUT/DELETE /api/patients[/{id}]` | xoá mềm | ✓ | ✓ | | |
| `GET /api/doctors[/{id}]`, `GET /api/doctors/specialties` | `specialty` | ✓ | ✓ | ✓ | ✓ |
| `GET /api/doctors/{id}/slots` | `date`, `available` | ✓ | ✓ | ✓ | ✓ |
| `POST/PUT/DELETE /api/doctors...` | bác sĩ, chuyên khoa, slot | ✓ | | | |
| `GET /api/appointments[/{id}]` | `patientId` | ✓ | ✓ | ✓ | của mình |
| `POST /api/appointments` | **Idempotency-Key** | ✓ | ✓ | | của mình |
| `PUT /api/appointments/{id}/reschedule`, `/cancel` | `{"slotId":..}` | ✓ | ✓ | | của mình |
| `PUT /api/appointments/{id}/confirm` | | ✓ | ✓ | | |
| `POST /api/examinations` | lịch phải CONFIRMED | ✓ | | ✓ | |
| `GET /api/examinations[/{id}]` | | ✓ | | ✓ | của mình |
| `GET /api/billings[/{id}]` | | ✓ | ✓ | | của mình |
| `POST /api/billings/{id}/pay` | **Idempotency-Key** | ✓ | ✓ | | của mình |
| `GET /api/notifications` | | ✓ | ✓ | | |

## Ví dụ body

```json
POST /api/patients      {"fullName":"Demo","dateOfBirth":"1990-01-01","gender":"OTHER","phone":"0912345678"}
POST /api/appointments  {"patientId":1,"slotId":5,"note":"demo"}
POST /api/examinations  {"appointmentId":1,"diagnosis":"Kết quả mô phỏng","fee":200000}
POST /api/doctors/1/slots {"startTime":"2027-03-01T01:00:00Z","endTime":"2027-03-01T01:30:00Z"}
```

Thời gian là UTC (08:00 giờ Việt Nam = `01:00Z`).

## Lỗi

```json
{"timestamp":"...","status":409,"code":"SLOT_UNAVAILABLE","message":"...","correlationId":"demo-001","details":[]}
```

| Status | Ý nghĩa |
| --- | --- |
| 400 | Dữ liệu sai, thiếu `Idempotency-Key` |
| 401 / 403 | Thiếu token / không đủ quyền |
| 404 | Không tồn tại |
| 409 | Slot bận, trạng thái không hợp lệ, trùng dữ liệu, đã thanh toán |
| 422 | Dùng lại `Idempotency-Key` cho nội dung khác |
| 503 | Service phụ thuộc không sẵn sàng |

API `/internal/**` chỉ dùng giữa các service, gateway từ chối.
