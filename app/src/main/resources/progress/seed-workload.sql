-- Run by the app (POST /lab/progress/workload/seed?min=10&max=100, token-protected) on one connection, so setseed holds.
-- Each task gets min..max linked work items (deterministic per task); 1 task in 200 gets none.
-- Progress is a workflow-stage value; about 8% are not started (NULL) and 5% are inactive.
SELECT setseed(0.42);
TRUNCATE work_item RESTART IDENTITY;
ALTER TABLE work_item SET UNLOGGED;
DROP INDEX IF EXISTS work_item_task;
INSERT INTO work_item (task_id, progress, active)
SELECT t.id,
       CASE WHEN random() < 0.08 THEN NULL ELSE (ARRAY [0, 10, 30, 50, 70, 90, 100])[1 + floor(random() * 7)::int] END,
       random() >= 0.05
FROM wl_node t,
     generate_series(1, CASE WHEN t.id % 200 = 0 THEN 0 ELSE :min + (t.id * 7919) % (:max - :min + 1) END) s
WHERE NOT EXISTS (SELECT 1 FROM wl_node c WHERE c.parent_id = t.id);
ALTER TABLE work_item SET LOGGED;
CREATE INDEX work_item_task ON work_item (task_id);
ANALYZE work_item;
SELECT count(*) AS work_items FROM work_item;
