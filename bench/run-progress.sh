#!/usr/bin/env bash
# Usage: bench/run-progress.sh
# Lab 4: one task save on a 105,051-node WBS. BEFORE recalculates the whole project, AFTER only the ancestors.
# Median of 7 after 2 warm-ups each, then a consistency check: 200 AFTER saves must equal one full rebuild.
set -euo pipefail
cd "$(dirname "$0")/.."
TOKEN=$(grep '^LAB_ADMIN_TOKEN=' .env | cut -d= -f2)
BASE=${BASE:-http://localhost:8081}/lab/progress
post() { curl -sf -XPOST -H "X-Lab-Token: $TOKEN" "$BASE$1"; }
leaf() { echo $((1000001 + (RANDOM * 32768 + RANDOM) % 100000)); }
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT

post /projects/2/rebuild > "$TMP/init.json"
for v in before after; do
  for i in 1 2; do post "/$v/tasks/$(leaf)?progress=$((RANDOM % 101))" >/dev/null; done
  for i in $(seq 1 7); do post "/$v/tasks/$(leaf)?progress=$((RANDOM % 101))"; echo; done > "$TMP/$v.jsonl"
done
for i in $(seq 1 200); do post "/after/tasks/$(leaf)?progress=$((RANDOM % 101))"; echo; done | tail -1 > "$TMP/incremental-root.json"
SQL="docker exec -i lab-db psql -U lab -qtA"
$SQL -c "DROP TABLE IF EXISTS progress_check; CREATE TABLE progress_check AS SELECT node_id, measured, percent, weight, unmeasured FROM progress_snapshot WHERE base_date = (SELECT max(base_date) FROM progress_snapshot)" >/dev/null
post /projects/2/rebuild > "$TMP/rebuild-root.json"
$SQL -c "SELECT count(*) FROM progress_snapshot s JOIN progress_check c USING (node_id) WHERE s.base_date = (SELECT max(base_date) FROM progress_snapshot) AND (s.measured, s.percent, s.weight, s.unmeasured) IS DISTINCT FROM (c.measured, c.percent, c.weight, c.unmeasured)" | tr -d ' ' > "$TMP/diff.txt"
$SQL -c "DROP TABLE progress_check" >/dev/null

python3 - "$TMP" <<'PY'
import json, sys, datetime, statistics
tmp = sys.argv[1]
def runs(v): return [json.loads(l) for l in open(f"{tmp}/{v}.jsonl") if l.strip()]
def summary(v):
    r = runs(v)
    return {"variant": v, "medianMs": statistics.median(x["ms"] for x in r),
            "nodesRead": r[-1]["nodesRead"], "rowsWritten": r[-1]["rowsWritten"], "runs": [x["ms"] for x in r]}
inc, full = json.load(open(f"{tmp}/incremental-root.json")), json.load(open(f"{tmp}/rebuild-root.json"))
out = {"lab": "progress-recalc", "at": datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds"),
       "nodes": 105051, "before": summary("before"), "after": summary("after"),
       "consistency": {"saves": 200, "incrementalRoot": inc.get("rootPercent"), "rebuildRoot": full.get("rootPercent"),
                       "rebuildMs": full["ms"], "rowsCompared": full["rowsWritten"],
                       "rowsDifferent": int(open(f"{tmp}/diff.txt").read().strip())}}
json.dump(out, open("bench/results/progress-recalc.json", "w"), indent=2, ensure_ascii=False)
print(json.dumps({k: out[k] for k in ("before", "after", "consistency")}, ensure_ascii=False, indent=1))
PY
