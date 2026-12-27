#!/usr/bin/env bash
# Tạo data view "hospital-logs-*" (chạy một lần khi Kibana đã sẵn sàng).
set -euo pipefail
KIBANA="${KIBANA_URL:-http://localhost:5601}"
curl -fsS -X POST "$KIBANA/api/data_views/data_view" \
  -H 'kbn-xsrf: true' -H 'Content-Type: application/json' \
  -d '{"data_view":{"id":"hospital-logs","title":"hospital-logs-*","name":"Hospital logs","timeFieldName":"@timestamp"},"override":true}'
echo
