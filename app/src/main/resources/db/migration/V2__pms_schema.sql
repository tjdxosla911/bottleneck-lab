-- Lab 2: PMS (project management system) data model, fake data only
CREATE TABLE project (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    department  VARCHAR(50)  NOT NULL
);

CREATE TABLE task (
    id             BIGSERIAL    PRIMARY KEY,
    project_id     BIGINT       NOT NULL REFERENCES project (id),
    wbs_code       VARCHAR(30)  NOT NULL,
    name           VARCHAR(200) NOT NULL,
    assignee       VARCHAR(50)  NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    planned_start  DATE         NOT NULL,
    planned_end    DATE         NOT NULL,
    progress       INTEGER      NOT NULL,
    updated_at     TIMESTAMP    NOT NULL
);

CREATE INDEX idx_task_project_status ON task (project_id, status);
CREATE INDEX idx_project_department ON project (department);
