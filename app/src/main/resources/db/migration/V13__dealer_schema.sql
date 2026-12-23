-- Lab 5: dealer main screen. Construction dealers, their crews (technicians and helpers), jobs, daily site
-- assignments and per-worker payments. Data is seeded by bench/seed-dealer.sql (fake data, sized per run).
CREATE TABLE dl_dealer (
    id     INT PRIMARY KEY,
    name   VARCHAR(40) NOT NULL,
    region VARCHAR(20) NOT NULL
);

CREATE TABLE dl_worker (
    id        INT PRIMARY KEY,
    dealer_id INT         NOT NULL REFERENCES dl_dealer (id),
    name      VARCHAR(20) NOT NULL,
    grade     VARCHAR(10) NOT NULL,        -- TECH | HELPER
    active    BOOLEAN     NOT NULL
);

CREATE TABLE dl_job (
    id         INT PRIMARY KEY,
    dealer_id  INT         NOT NULL REFERENCES dl_dealer (id),
    site_name  VARCHAR(60) NOT NULL,
    product    VARCHAR(10) NOT NULL,
    start_date DATE        NOT NULL,
    end_date   DATE        NOT NULL
);

CREATE TABLE dl_assignment (
    id        BIGINT PRIMARY KEY,
    job_id    INT  NOT NULL,
    worker_id INT  NOT NULL,
    work_date DATE NOT NULL
);

-- No dealer_id here on purpose: like the legacy schema, a payment reaches its dealer through the job.
CREATE TABLE dl_payment (
    id        BIGINT PRIMARY KEY,
    job_id    INT         NOT NULL,
    worker_id INT         NOT NULL,
    amount    INT         NOT NULL,
    due_on    DATE        NOT NULL,
    status    VARCHAR(10) NOT NULL         -- PAID | WAIT
);

-- The same indexes serve BEFORE and AFTER.
CREATE INDEX idx_dl_worker_dealer ON dl_worker (dealer_id);
CREATE INDEX idx_dl_job_dealer_start ON dl_job (dealer_id, start_date);
CREATE INDEX idx_dl_assignment_job ON dl_assignment (job_id);
CREATE INDEX idx_dl_assignment_date ON dl_assignment (work_date);
CREATE INDEX idx_dl_payment_job ON dl_payment (job_id);
CREATE INDEX idx_dl_payment_due ON dl_payment (due_on);
