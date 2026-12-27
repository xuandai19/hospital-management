#!/usr/bin/env bash
# Chạy một lần khi volume PostgreSQL còn trống (docker-entrypoint-initdb.d).
set -e
: "${PATIENT_DB_PASSWORD:?}" "${DOCTOR_DB_PASSWORD:?}" "${APPOINTMENT_DB_PASSWORD:?}"
: "${EXAMINATION_DB_PASSWORD:?}" "${BILLING_DB_PASSWORD:?}" "${NOTIFICATION_DB_PASSWORD:?}"

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
  -v patient_pw="$PATIENT_DB_PASSWORD" \
  -v doctor_pw="$DOCTOR_DB_PASSWORD" \
  -v appointment_pw="$APPOINTMENT_DB_PASSWORD" \
  -v examination_pw="$EXAMINATION_DB_PASSWORD" \
  -v billing_pw="$BILLING_DB_PASSWORD" \
  -v notification_pw="$NOTIFICATION_DB_PASSWORD" \
  -f /init/init-db.sql
