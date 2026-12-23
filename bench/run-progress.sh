#!/usr/bin/env bash
# Usage: bench/run-progress.sh
# Lab 4 on the 105,051-node WBS (project 2).
#   before.save  : one save, value recorded only (2 warm-ups, median of 7)
#   before.batch : one full recalculation, the nightly/manual run (2 warm-ups, median of 7)
#   after        : one save, ancestors recalculated in the same transaction (2 warm-ups, median of 7)
# Plus, against the live database: when a saved value reaches the snapshot on each side,
# and 200 AFTER saves compared row by row with a full recalculation.
set -euo pipefail
cd "$(dirname "$0")/.."
TOKEN=$(grep '^LAB_ADMIN_TOKEN=' .env | cut -d= -f2)
BASE=${BASE:-http://localhost:8081}/lab/progress
ROOT=100000
post() { curl -sf -XPOST -H "X-Lab-Token: $TOKEN" "$BASE$1"; }
sql() { docker exec -i lab-db psql -U lab -qtA -c "$1"; }
leaf() { echo $((1000001 + (RANDOM * 32768 + RANDOM) % 100000)); }
# an in-progress task, so a new value always changes its result (a DONE task counts as 100% whatever is typed)
in_progress_leaf() { sql "SELECT id FROM wbs_node WHERE project_id = 2 AND status_name = '진행' ORDER BY random() LIMIT 1"; }
snap() { sql "SELECT measured, percent, computed_at FROM progress_snapshot WHERE node_id = $1 AND base_date = (SELECT max(base_date) FROM progress_snapshot)"; }
other_progress() { sql "SELECT (coalesce(progress, 0) + 37) % 101 FROM wbs_node WHERE id = $1"; }
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT

post /projects/2/rebuild > /dev/null   # start from today's snapshot

# --- BEFORE: save only records the value
for i in 1 2; do post "/before/tasks/$(leaf)?progress=$((RANDOM % 101))" >/dev/null; done
for i in $(seq 1 7); do post "/before/tasks/$(leaf)?progress=$((RANDOM % 101))"; echo; done > "$TMP/before-save.jsonl"

post /projects/2/rebuild > /dev/null
L=$(in_progress_leaf); P=$(sql "SELECT parent_id FROM wbs_node WHERE id = $L")
L0=$(snap "$L"); R0=$(snap $ROOT)
post "/before/tasks/$L?progress=$(other_progress "$L")" > /dev/null
L1=$(snap "$L"); R1=$(snap $ROOT)
post /projects/2/rebuild > /dev/null
L2=$(snap "$L"); R2=$(snap $ROOT)
echo "{\"task\": $L, \"taskUnchangedAfterSave\": $([ "$L0" = "$L1" ] && echo true || echo false),
  \"rootUnchangedAfterSave\": $([ "$R0" = "$R1" ] && echo true || echo false),
  \"taskChangedAfterBatch\": $([ "${L1%|*}" != "${L2%|*}" ] && echo true || echo false),
  \"rootRecalculatedByBatch\": $([ "$R1" != "$R2" ] && echo true || echo false)}" > "$TMP/before-reflection.json"

# --- BEFORE: the batch that makes saves visible
for i in 1 2; do post /projects/2/rebuild >/dev/null; done
for i in $(seq 1 7); do post /projects/2/rebuild; echo; done > "$TMP/before-batch.jsonl"

# --- AFTER: save recalculates the ancestors
for i in 1 2; do post "/after/tasks/$(leaf)?progress=$((RANDOM % 101))" >/dev/null; done
for i in $(seq 1 7); do post "/after/tasks/$(leaf)?progress=$((RANDOM % 101))"; echo; done > "$TMP/after.jsonl"

L=$(in_progress_leaf); P=$(sql "SELECT parent_id FROM wbs_node WHERE id = $L")
L0=$(snap "$L"); P0=$(snap "$P"); R0=$(snap $ROOT)
post "/after/tasks/$L?progress=$(other_progress "$L")" > /dev/null
L1=$(snap "$L"); P1=$(snap "$P"); R1=$(snap $ROOT)
echo "{\"task\": $L, \"taskChangedOnSave\": $([ "${L0%|*}" != "${L1%|*}" ] && echo true || echo false),
  \"parentRecalculatedOnSave\": $([ "$P0" != "$P1" ] && echo true || echo false),
  \"rootRecalculatedOnSave\": $([ "$R0" != "$R1" ] && echo true || echo false)}" > "$TMP/after-reflection.json"

# --- AFTER: 200 saves must equal one full recalculation, row by row
for i in $(seq 1 200); do post "/after/tasks/$(leaf)?progress=$((RANDOM % 101))" >/dev/null; done
sql "DROP TABLE IF EXISTS progress_check; CREATE TABLE progress_check AS SELECT node_id, measured, percent, weight, unmeasured FROM progress_snapshot WHERE base_date = (SELECT max(base_date) FROM progress_snapshot)" >/dev/null
post /projects/2/rebuild > "$TMP/rebuild.json"
sql "SELECT count(*) FROM progress_snapshot s JOIN progress_check c USING (node_id) WHERE s.base_date = (SELECT max(base_date) FROM progress_snapshot) AND (s.measured, s.percent, s.weight, s.unmeasured) IS DISTINCT FROM (c.measured, c.percent, c.weight, c.unmeasured)" > "$TMP/diff.txt"
sql "DROP TABLE progress_check" >/dev/null

python3 - "$TMP" <<'PY'
import json, sys, datetime, statistics
tmp = sys.argv[1]
def runs(name): return [json.loads(l) for l in open(f"{tmp}/{name}.jsonl") if l.strip()]
def summary(name):
    r = runs(name)
    return {"medianMs": statistics.median(x["ms"] for x in r), "nodesRead": r[-1]["nodesRead"],
            "rowsWritten": r[-1]["rowsWritten"], "rootReflected": r[-1]["rootReflected"], "runs": [x["ms"] for x in r]}
rebuild = json.load(open(f"{tmp}/rebuild.json"))
out = {"lab": "progress-recalc", "at": datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds"),
       "nodes": rebuild["nodesRead"],
       "before": {"save": summary("before-save"), "batch": summary("before-batch"),
                  "reflection": json.load(open(f"{tmp}/before-reflection.json"))},
       "after": {**summary("after"), "reflection": json.load(open(f"{tmp}/after-reflection.json"))},
       "consistency": {"saves": 200, "rowsCompared": rebuild["rowsWritten"],
                       "rowsDifferent": int(open(f"{tmp}/diff.txt").read().strip())}}
json.dump(out, open("bench/results/progress-recalc.json", "w"), indent=2, ensure_ascii=False)
b, a = out["before"], out["after"]
print(f"before.save  {b['save']['medianMs']:9.2f} ms  rows {b['save']['rowsWritten']}  reflected {b['save']['rootReflected']}")
print(f"before.batch {b['batch']['medianMs']:9.2f} ms  rows {b['batch']['rowsWritten']}")
print(f"after        {a['medianMs']:9.2f} ms  rows {a['rowsWritten']}  reflected {a['rootReflected']}")
print("before reflection", b["reflection"]); print("after reflection ", a["reflection"]); print("consistency", out["consistency"])
PY
