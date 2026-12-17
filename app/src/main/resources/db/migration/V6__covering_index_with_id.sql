-- Lab 3 fix: a covering index must hold EVERY selected column. V5 left out id, so PostgreSQL
-- still had to visit the table for each row and never chose an Index Only Scan.
DROP INDEX idx_task_assignee_cover;
CREATE INDEX idx_task_assignee_cover ON task (assignee) INCLUDE (id, status, progress, planned_end);
ANALYZE task;
