-- Page views from the internet (requests that came through the Cloudflare Tunnel), for the admin back office.
-- Kept 90 days (VisitRetentionScheduler).
CREATE TABLE visit_log (
    id            BIGSERIAL PRIMARY KEY,
    at            TIMESTAMPTZ  NOT NULL,
    day           DATE         NOT NULL,
    ip            VARCHAR(45)  NOT NULL,
    country       VARCHAR(2),
    city          VARCHAR(80),
    path          VARCHAR(300) NOT NULL,
    referrer      VARCHAR(500),
    referrer_host VARCHAR(200),
    user_agent    VARCHAR(400),
    bot           BOOLEAN      NOT NULL
);
CREATE INDEX idx_visit_log_at ON visit_log (at);
