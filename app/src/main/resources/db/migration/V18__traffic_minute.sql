-- Requests from the internet, counted per minute (RPM chart on /admin/visits). Kept 90 days.
CREATE TABLE traffic_minute (
    minute   TIMESTAMPTZ PRIMARY KEY,
    requests INT NOT NULL,
    pages    INT NOT NULL,
    errors   INT NOT NULL,
    p95_ms   INT NOT NULL,
    max_ms   INT NOT NULL
);
