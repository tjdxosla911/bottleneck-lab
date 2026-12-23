#!/usr/bin/env bash
# Usage: bench/run-event-ramp.sh [variant] [stock]   env: RATES=1000,2000,... STAGE_SEC=15
# Steps the order rate up and checks afterwards that exactly `stock` orders exist in the DB.
set -euo pipefail
cd "$(dirname "$0")/.."
VARIANT=${1:-after}; STOCK=${2:-10000}
TOKEN=$(grep '^LAB_ADMIN_TOKEN=' .env | cut -d= -f2)
docker restart lab-app >/dev/null
for i in $(seq 1 60); do curl -sf localhost:8081/actuator/health >/dev/null && break; sleep 1; done
curl -sf -X POST -H "X-Lab-Token: $TOKEN" "localhost:8081/lab/event/reset?stock=$STOCK" >/dev/null
for i in 1 2 3; do curl -s -o /dev/null -X POST "localhost:8081/lab/event/$VARIANT/order?userId=warm-$i" || true; done
curl -sf -X POST -H "X-Lab-Token: $TOKEN" "localhost:8081/lab/event/reset?stock=$STOCK" >/dev/null
docker run --rm --network host -u "$(id -u):$(id -g)" --ulimit nofile=65536:65536 \
  -v "$PWD/bench:/bench:ro" -v "$PWD/bench/results:/results" \
  -e VARIANT="$VARIANT" -e RATES="${RATES:-1000,2000,4000,8000,12000}" -e STAGE_SEC="${STAGE_SEC:-15}" \
  grafana/k6 run --quiet /bench/event-ramp.js 2>&1 | grep -v 'level=warning' | tail -2
sleep 3
STATS=$(curl -s localhost:8081/lab/event/stats)
python3 - "bench/results/event-ramp-$VARIANT.json" "$STATS" "$VARIANT" "$STOCK" "$(nproc)" <<'PY'
import json, sys
path, stats, variant, stock, cpus = sys.argv[1], json.loads(sys.argv[2]), sys.argv[3], int(sys.argv[4]), int(sys.argv[5])
r = json.load(open(path))
orders = stats['ordersBefore'] if variant == 'before' else stats['ordersAfter']
r.update(stock=stock, ordersInDb=orders, oversold=max(0, orders - stock), dbStockAfter=stats['dbStock'],
         host=f'{cpus} cores, k6 on the same machine')
json.dump(r, open(path, 'w'), indent=2, ensure_ascii=False)
print(json.dumps(r, ensure_ascii=False, indent=1))
PY
