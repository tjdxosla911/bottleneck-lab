#!/usr/bin/env bash
# Usage: bench/run-excel.sh <before|after> [users]
# Restarts the app first so every run starts from the same cold heap.
set -euo pipefail
cd "$(dirname "$0")/.."
VARIANT=${1:?before|after}; USERS=${2:-20}
docker restart lab-app >/dev/null
for i in $(seq 1 60); do curl -sf localhost:8081/actuator/health >/dev/null && break; sleep 1; done
docker run --rm --network host -u "$(id -u):$(id -g)" \
  -v "$PWD/bench:/bench:ro" -v "$PWD/bench/results:/results" \
  -e VARIANT="$VARIANT" -e USERS="$USERS" -e DURATION="${DURATION:-90s}" grafana/k6 run --quiet /bench/excel-rush.js 2>&1 | grep -v '^\s*$' | tail -20
