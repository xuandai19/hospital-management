# Kiến trúc

## Thành phần và ranh giới dữ liệu

```mermaid
flowchart LR
  C[Client / Postman] -->|JWT| G[api-gateway :8080]
  G --> P[patient] & D[doctor] & A[appointment] & E[examination] & B[billing] & N[notification]
  A -->|REST| D
  A -->|REST| P
  E -->|REST| A
  P --- P1[(patient_db)]
  D --- D1[(doctor_db)]
  A --- A1[(appointment_db)]
  E --- E1[(examination_db)]
  B --- B1[(billing_db)]
  N --- N1[(notification_db)]
  A & E & B -->|outbox| MQ{{RabbitMQ hospital.events}}
  MQ --> D & A & B & N
```

Mỗi database có user riêng và đã `REVOKE CONNECT ... FROM PUBLIC`, nên service không đọc được dữ liệu của nhau.

## Sự kiện

| Routing key | Publisher | Queue nhận |
| --- | --- | --- |
| `appointment.booked`, `.confirmed` | appointment | notification |
| `appointment.rescheduled`, `.cancelled` | appointment | notification, doctor (nhả slot) |
| `examination.completed` | examination | billing, appointment |
| `invoice.created`, `.paid` | billing | notification |

Mỗi queue có DLQ `<queue>.dlq`; consumer thử 3 lần rồi chuyển vào DLQ.

## Đặt lịch

```mermaid
sequenceDiagram
  participant C as Client
  participant A as appointment
  participant P as patient
  participant D as doctor
  participant DB as appointment_db
  C->>A: POST /api/appointments (Idempotency-Key)
  A->>DB: claim key
  A->>P: GET bệnh nhân
  A->>D: hold slot (holderRef)
  alt slot bận
    D-->>A: 409
    A->>DB: bỏ claim
    A-->>C: 409 SLOT_UNAVAILABLE
  else giữ được
    A->>DB: TX: appointment + idempotency + outbox
    Note over A,D: lưu lỗi thì release slot
    A-->>C: 201
  end
  A--)MQ: outbox relay publish appointment.booked
```

## Khám, hoá đơn, thông báo

```mermaid
sequenceDiagram
  participant Doc as Bác sĩ
  participant E as examination
  participant A as appointment
  participant MQ as RabbitMQ
  participant B as billing
  participant N as notification
  Doc->>E: POST /api/examinations
  E->>A: lịch đã CONFIRMED?
  E->>E: TX: kết quả + outbox
  E--)MQ: examination.completed
  MQ--)A: đánh dấu COMPLETED
  MQ--)B: tạo hoá đơn (idempotent)
  B--)MQ: invoice.created
  MQ--)N: ghi thông báo mô phỏng
```

`correlationId` đi theo header HTTP và nằm trong phong bì sự kiện, nên một request truy vết được xuyên cả phần bất đồng bộ.
