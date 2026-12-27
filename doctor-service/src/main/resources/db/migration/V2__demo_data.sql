INSERT INTO specialties (code, name) VALUES ('NOI', 'Nội tổng quát'), ('NHI', 'Nhi khoa'), ('TIM', 'Tim mạch');
INSERT INTO doctors (full_name, specialty_id)
SELECT v.name, s.id
FROM (VALUES ('BS. Demo Nội', 'NOI'), ('BS. Demo Nhi', 'NHI'), ('BS. Demo Tim', 'TIM')) AS v(name, code)
JOIN specialties s ON s.code = v.code;
-- Khung giờ 30 phút, 08:00-11:30 giờ Việt Nam (01:00-04:30 UTC), cho 60 ngày kể từ lúc migrate.
INSERT INTO schedule_slots (doctor_id, start_time, end_time)
SELECT d.id, t.slot, t.slot + INTERVAL '30 minutes'
FROM doctors d
CROSS JOIN (
    SELECT ((CURRENT_DATE + day_no)::timestamp + INTERVAL '1 hour' + half * INTERVAL '30 minutes') AT TIME ZONE 'UTC' AS slot
    FROM generate_series(1, 60) AS day_no
    CROSS JOIN generate_series(0, 7) AS half
) t;
