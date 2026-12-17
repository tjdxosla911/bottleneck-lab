-- Lab 3: indexes the query cases rely on
CREATE INDEX idx_task_updated_at     ON task (updated_at);
CREATE INDEX idx_task_name_pattern   ON task (name varchar_pattern_ops);
CREATE INDEX idx_task_status_end     ON task (status, planned_end);
CREATE INDEX idx_task_assignee_cover ON task (assignee) INCLUDE (status, progress, planned_end);
ANALYZE task;
