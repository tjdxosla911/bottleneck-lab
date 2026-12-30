-- Limited live-demo access: visitors ask for a token on /live, the admin issues one on /admin/demo.
-- Only the SHA-256 of a token is stored; the token itself is shown once, when it is issued.
CREATE TABLE demo_request (
    id         BIGSERIAL PRIMARY KEY,
    created_at TIMESTAMPTZ  NOT NULL,
    name       VARCHAR(50)  NOT NULL,
    org        VARCHAR(100),
    contact    VARCHAR(120) NOT NULL,
    purpose    VARCHAR(500),
    ip         VARCHAR(45)  NOT NULL,
    status     VARCHAR(10)  NOT NULL
);
CREATE TABLE demo_token (
    id           BIGSERIAL PRIMARY KEY,
    token_hash   VARCHAR(64)  NOT NULL UNIQUE,
    label        VARCHAR(100) NOT NULL,
    max_runs     INT          NOT NULL,
    used_runs    INT          NOT NULL,
    expires_at   TIMESTAMPTZ  NOT NULL,
    revoked      BOOLEAN      NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    last_used_at TIMESTAMPTZ,
    request_id   BIGINT REFERENCES demo_request (id)
);
