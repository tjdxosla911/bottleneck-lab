-- Lab 4, scale run: every task carries 10~100 linked work items, so 100k tasks become millions of rows.
-- The tree is a lab-local copy of project 2 (root, 50 phases, 5,000 groups, 100,000 tasks) with a manual
-- weight per node; work items are seeded by bench/seed-workload.sql, not here, so startup stays fast.

CREATE TABLE wl_node (
    id        BIGINT PRIMARY KEY,
    parent_id BIGINT REFERENCES wl_node (id),
    depth     INT NOT NULL,
    weight    NUMERIC(8, 1)
);
CREATE INDEX wl_node_parent ON wl_node (parent_id);

INSERT INTO wl_node (id, parent_id, depth, weight)
SELECT id, parent_id, array_length(string_to_array(wbs_code, '.'), 1) - 1, (id % 5) + 1
FROM wbs_node
WHERE project_id = 2
ORDER BY array_length(string_to_array(wbs_code, '.'), 1), id;

-- progress: 0~100 by workflow stage; NULL means not started. Inactive items leave both sum and count.
CREATE TABLE work_item (
    id       BIGSERIAL PRIMARY KEY,
    task_id  BIGINT NOT NULL,
    progress NUMERIC(5, 1),
    active   BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE INDEX work_item_task ON work_item (task_id);

-- AFTER keeps these current on every save.
CREATE TABLE wl_progress (
    node_id BIGINT PRIMARY KEY,
    percent NUMERIC(12, 6) NOT NULL
);

-- BEFORE: output of the full recalculation (the nightly batch).
CREATE TABLE wl_batch (
    node_id BIGINT PRIMARY KEY,
    percent NUMERIC(12, 6) NOT NULL
);
