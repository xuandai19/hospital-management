#!/bin/sh
# Chạy một lần sau khi Elasticsearch sẵn sàng: xoá log sau 7 ngày, cố định kiểu trường.
set -eu
ES=http://elasticsearch:9200
JSON='Content-Type: application/json'

curl -fsS -X PUT "$ES/_ilm/policy/hospital-logs" -H "$JSON" -d '{
  "policy": {"phases": {"hot": {"actions": {}}, "delete": {"min_age": "7d", "actions": {"delete": {}}}}}
}'

curl -fsS -X PUT "$ES/_index_template/hospital-logs" -H "$JSON" -d '{
  "index_patterns": ["hospital-logs-*"],
  "template": {
    "settings": {"number_of_shards": 1, "number_of_replicas": 0, "index.lifecycle.name": "hospital-logs"},
    "mappings": {"properties": {
      "@timestamp":    {"type": "date"},
      "service":       {"type": "keyword"},
      "level":         {"type": "keyword"},
      "correlationId": {"type": "keyword"},
      "logger":        {"type": "keyword"},
      "message":       {"type": "text"}
    }}
  }
}'
echo " elasticsearch setup done"
