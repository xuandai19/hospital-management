#!/usr/bin/env bash
# Sinh JWT demo (HS256).  Usage: JWT_SECRET=... scripts/gen-token.sh ADMIN|RECEPTIONIST|DOCTOR|PATIENT [patientId]
set -euo pipefail
: "${JWT_SECRET:?Cần đặt biến JWT_SECRET}"
role="${1:?Thiếu vai trò}"
patient_id="${2:-}"
now=$(date +%s)
b64() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }

header=$(printf '{"alg":"HS256","typ":"JWT"}' | b64)
claims="\"iss\":\"hospital-demo\",\"sub\":\"demo-${role,,}\",\"role\":\"${role}\",\"iat\":${now},\"exp\":$((now + ${TTL:-3600}))"
if [ -n "$patient_id" ]; then
  claims="${claims},\"patientId\":${patient_id}"
fi
payload=$(printf '{%s}' "$claims" | b64)
signature=$(printf '%s.%s' "$header" "$payload" | openssl dgst -sha256 -hmac "$JWT_SECRET" -binary | b64)
echo "${header}.${payload}.${signature}"
