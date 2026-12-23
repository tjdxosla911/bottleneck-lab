-- Lab 4: progress engine. Rules are versioned data, snapshots record which policy version produced them.

-- A policy is published once and then read-only; a project points at the version it uses.
CREATE TABLE progress_policy (
    version       INTEGER      PRIMARY KEY,
    weighting     VARCHAR(20)  NOT NULL,          -- EQUAL | PLANNED_HOURS
    done_is_full  BOOLEAN      NOT NULL,          -- a DONE task counts as 100% whatever was typed
    note          VARCHAR(200) NOT NULL,
    published_at  TIMESTAMP    NOT NULL
);

CREATE TABLE wbs_project (
    id              BIGINT       PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    policy_version  INTEGER      NOT NULL REFERENCES progress_policy (version)
);

-- Admins name statuses freely; logic only ever reads the category.
CREATE TABLE status_mapping (
    project_id   BIGINT      NOT NULL REFERENCES wbs_project (id),
    status_name  VARCHAR(30) NOT NULL,
    category     VARCHAR(20) NOT NULL,            -- TODO | IN_PROGRESS | DONE
    PRIMARY KEY (project_id, status_name)
);

CREATE TABLE wbs_node (
    id             BIGINT       PRIMARY KEY,
    project_id     BIGINT       NOT NULL REFERENCES wbs_project (id),
    parent_id      BIGINT       REFERENCES wbs_node (id),
    wbs_code       VARCHAR(40)  NOT NULL,         -- shown: 1.2.10
    sort_key       VARCHAR(80)  NOT NULL,         -- sorted: 0001.0002.0010
    name           VARCHAR(200) NOT NULL,
    status_name    VARCHAR(30),
    progress       INTEGER,                       -- typed by the assignee, may be empty
    planned_hours  NUMERIC(8,1)                   -- may be empty
);
CREATE INDEX idx_wbs_node_parent ON wbs_node (parent_id);
CREATE INDEX idx_wbs_node_project_sort ON wbs_node (project_id, sort_key);

-- Natural key only, so an upsert consumes no sequence value.
CREATE TABLE progress_snapshot (
    node_id         BIGINT       NOT NULL REFERENCES wbs_node (id),
    base_date       DATE         NOT NULL,
    measured        BOOLEAN      NOT NULL,
    percent         NUMERIC(5,1),
    weight          NUMERIC(12,1),
    unmeasured      INTEGER      NOT NULL,        -- leaves below this node that could not be measured
    reason          VARCHAR(200),
    policy_version  INTEGER      NOT NULL,
    computed_at     TIMESTAMP    NOT NULL,
    PRIMARY KEY (node_id, base_date)
);
