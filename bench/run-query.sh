#!/usr/bin/env bash
# Usage: bench/run-query.sh
# Lab 3: runs every query case (BEFORE/AFTER, median of 5 after a warm-up) and saves bench/results/query-cases.json
set -euo pipefail
cd "$(dirname "$0")/.."
TOKEN=$(grep '^LAB_ADMIN_TOKEN=' .env | cut -d= -f2)
BASE=${BASE:-http://localhost:8081}
# Index Only Scan needs an up-to-date visibility map
docker exec lab-db psql -U lab -qc 'VACUUM ANALYZE task' >/dev/null
IDS=$(curl -sf "$BASE/lab/query/cases" | python3 -c "import json,sys;print(' '.join(c['id'] for c in json.load(sys.stdin)))")
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT
for id in $IDS; do
  curl -sf -H "X-Lab-Token: $TOKEN" "$BASE/lab/query/$id" > "$TMP/$id.json"
  python3 -c "import json,sys;c=json.load(open(sys.argv[1]));print(f\"{sys.argv[2]:24} before {c['before']['executionMs']:9.2f} ms  after {c['after']['executionMs']:8.2f} ms\")" "$TMP/$id.json" "$id"
done
python3 - "$TMP" $IDS <<'PY'
import json, sys, datetime
tmp, ids = sys.argv[1], sys.argv[2:]
out = {"lab": "query-cases", "at": datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds"),
       "cases": [json.load(open(f"{tmp}/{i}.json")) for i in ids]}
json.dump(out, open("bench/results/query-cases.json", "w"), indent=2, ensure_ascii=False)
PY
