#!/usr/bin/env bash
# Usage: bench/run-event.sh <before|after> [users] [stock]
# Restarts the app, resets stock, runs k6, then adds the final DB state (oversold units) to the result.
set -euo pipefail
cd "$(dirname "$0")/.."
VARIANT=${1:?before|after}; USERS=${2:-1000}; STOCK=${3:-100}
TOKEN=$(grep '^LAB_ADMIN_TOKEN=' .env | cut -d= -f2)
docker restart lab-app >/dev/null
for i in $(seq 1 60); do curl -sf localhost:8081/actuator/health >/dev/null && break; sleep 1; done
curl -sf -X POST -H "X-Lab-Token: $TOKEN" "localhost:8081/lab/event/reset?stock=$STOCK" >/dev/null
docker run --rm --network host -u "$(id -u):$(id -g)" \
  -v "$PWD/bench:/bench:ro" -v "$PWD/bench/results:/results" \
  -e VARIANT="$VARIANT" -e USERS="$USERS" -e DURATION="${DURATION:-60s}" \
  grafana/k6 run --quiet --out "json=/results/.raw-event-$VARIANT-$USERS.json" /bench/event-open.js 2>&1 | grep -v 'level=warning' | tail -3
python3 bench/series.py "bench/results/.raw-event-$VARIANT-$USERS.json" "bench/results/series/event-$VARIANT-$USERS.json" event-open "$VARIANT" "$USERS"
rm -f "bench/results/.raw-event-$VARIANT-$USERS.json"
sleep 3
STATS=$(curl -s localhost:8081/lab/event/stats)
python3 - "bench/results/event-$VARIANT-$USERS.json" "$STATS" "$VARIANT" "$STOCK" <<'PY'
import json, sys
path, stats, variant, stock = sys.argv[1], json.loads(sys.argv[2]), sys.argv[3], int(sys.argv[4])
r = json.load(open(path))
orders = stats['ordersBefore'] if variant == 'before' else stats['ordersAfter']
r.update(stock=stock, ordersInDb=orders, oversold=max(0, orders - stock), dbStockAfter=stats['dbStock'])
json.dump(r, open(path, 'w'), indent=2, ensure_ascii=False)
print(json.dumps(r, ensure_ascii=False))
PY
