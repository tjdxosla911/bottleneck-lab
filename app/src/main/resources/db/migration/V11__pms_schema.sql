-- Mini PMS: workflows are data. Each work type has ordered steps with a progress value,
-- and transitions that say who may move an item from one step to another.
-- Tasks, work items and history are (re)built by the demo scenario on startup and every hour.

CREATE TABLE pms_member (
    id   VARCHAR(20) PRIMARY KEY,
    name VARCHAR(40) NOT NULL,
    role VARCHAR(20) NOT NULL            -- ASSIGNEE | REVIEWER | PM
);

CREATE TABLE pms_workflow (
    type VARCHAR(20) PRIMARY KEY,
    name VARCHAR(40) NOT NULL
);

CREATE TABLE pms_step (
    type     VARCHAR(20) NOT NULL REFERENCES pms_workflow (type),
    code     VARCHAR(20) NOT NULL,
    name     VARCHAR(40) NOT NULL,
    progress INT         NOT NULL,
    seq      INT         NOT NULL,
    PRIMARY KEY (type, code)
);

-- to_code NULL: the item stays where it is. REJECT with NULL marks it rejected; RESUBMIT clears the mark.
CREATE TABLE pms_transition (
    id         VARCHAR(40) PRIMARY KEY,
    type       VARCHAR(20) NOT NULL REFERENCES pms_workflow (type),
    from_code  VARCHAR(20) NOT NULL,
    to_code    VARCHAR(20),
    kind       VARCHAR(20) NOT NULL,     -- FORWARD | REJECT | RESUBMIT
    role       VARCHAR(20) NOT NULL,
    owner_only BOOLEAN     NOT NULL,
    label      VARCHAR(40) NOT NULL,
    seq        INT         NOT NULL
);

CREATE TABLE pms_task (
    id            BIGINT PRIMARY KEY,
    parent_id     BIGINT REFERENCES pms_task (id),
    wbs_code      VARCHAR(20)  NOT NULL,
    sort_key      VARCHAR(40)  NOT NULL,
    name          VARCHAR(80)  NOT NULL,
    weight        NUMERIC(6, 1),
    planned_start DATE,
    planned_end   DATE
);

CREATE TABLE pms_work_item (
    id          BIGINT PRIMARY KEY,
    task_id     BIGINT      NOT NULL REFERENCES pms_task (id),
    type        VARCHAR(20) NOT NULL REFERENCES pms_workflow (type),
    title       VARCHAR(80) NOT NULL,
    assignee_id VARCHAR(20) NOT NULL REFERENCES pms_member (id),
    step_code   VARCHAR(20) NOT NULL,
    rejected    BOOLEAN     NOT NULL DEFAULT FALSE,
    version     BIGINT      NOT NULL DEFAULT 0
);

CREATE TABLE pms_history (
    id         BIGSERIAL PRIMARY KEY,
    item_id    BIGINT      NOT NULL,
    member_id  VARCHAR(20) NOT NULL,
    from_code  VARCHAR(20) NOT NULL,
    to_code    VARCHAR(20) NOT NULL,
    kind       VARCHAR(20) NOT NULL,
    label      VARCHAR(40) NOT NULL,
    at         TIMESTAMP   NOT NULL
);

INSERT INTO pms_member VALUES
 ('kim',  '김하늘', 'ASSIGNEE'),
 ('lee',  '이도윤', 'ASSIGNEE'),
 ('park', '박서준', 'REVIEWER'),
 ('choi', '최유진', 'PM');

INSERT INTO pms_workflow VALUES ('REQ', '요구사항'), ('DEV', '개발'), ('DEF', '결함');

INSERT INTO pms_step VALUES
 ('REQ', 'DRAFT',    '작성',     10, 1),
 ('REQ', 'REVIEW',   '검토요청', 50, 2),
 ('REQ', 'REVIEWED', '검토완료', 80, 3),
 ('REQ', 'APPROVED', '승인',    100, 4),
 ('DEV', 'START',    '착수',     10, 1),
 ('DEV', 'CODING',   '개발중',   40, 2),
 ('DEV', 'CR',       '코드리뷰', 80, 3),
 ('DEV', 'DONE',     '완료',    100, 4),
 ('DEF', 'OPEN',     '등록',      0, 1),
 ('DEF', 'FIXING',   '조치중',   40, 2),
 ('DEF', 'FIXED',    '조치완료', 80, 3),
 ('DEF', 'VERIFIED', '확인',     90, 4),
 ('DEF', 'CLOSED',   '종료',    100, 5);

INSERT INTO pms_transition VALUES
 ('REQ-submit',   'REQ', 'DRAFT',    'REVIEW',   'FORWARD', 'ASSIGNEE', TRUE,  '검토 요청',          1),
 ('REQ-review',   'REQ', 'REVIEW',   'REVIEWED', 'FORWARD', 'REVIEWER', FALSE, '검토 완료',          2),
 ('REQ-back',     'REQ', 'REVIEW',   'DRAFT',    'REJECT',  'REVIEWER', FALSE, '반려 · 작성으로',     3),
 ('REQ-approve',  'REQ', 'REVIEWED', 'APPROVED', 'FORWARD', 'PM',       FALSE, '승인',               4),
 ('REQ-reopen',   'REQ', 'REVIEWED', 'REVIEW',   'REJECT',  'PM',       FALSE, '반려 · 검토요청으로', 5),
 ('DEV-begin',    'DEV', 'START',    'CODING',   'FORWARD', 'ASSIGNEE', TRUE,  '개발 시작',          1),
 ('DEV-cr',       'DEV', 'CODING',   'CR',       'FORWARD', 'ASSIGNEE', TRUE,  '리뷰 요청',          2),
 ('DEV-done',     'DEV', 'CR',       'DONE',     'FORWARD', 'REVIEWER', FALSE, '리뷰 통과',          3),
 ('DEV-back',     'DEV', 'CR',       'CODING',   'REJECT',  'REVIEWER', FALSE, '반려 · 개발중으로',   4),
 ('DEF-take',     'DEF', 'OPEN',     'FIXING',   'FORWARD', 'ASSIGNEE', TRUE,  '조치 시작',          1),
 ('DEF-fixed',    'DEF', 'FIXING',   'FIXED',    'FORWARD', 'ASSIGNEE', TRUE,  '조치 완료',          2),
 ('DEF-verify',   'DEF', 'FIXED',    'VERIFIED', 'FORWARD', 'REVIEWER', FALSE, '확인',               3),
 ('DEF-hold',     'DEF', 'FIXED',    NULL,       'REJECT',  'REVIEWER', FALSE, '반려 · 상태 유지',    4),
 ('DEF-resubmit', 'DEF', 'FIXED',    NULL,       'RESUBMIT','ASSIGNEE', TRUE,  '재조치 후 재제출',    5),
 ('DEF-close',    'DEF', 'VERIFIED', 'CLOSED',   'FORWARD', 'PM',       FALSE, '종료',               6),
 ('DEF-redo',     'DEF', 'VERIFIED', 'FIXING',   'REJECT',  'PM',       FALSE, '반려 · 조치중으로',   7);
