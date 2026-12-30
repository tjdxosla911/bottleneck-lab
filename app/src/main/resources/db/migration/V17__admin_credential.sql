-- The admin password once it has been changed on /admin/password (PBKDF2, never the password itself).
-- While this table is empty the ADMIN_PASSWORD environment variable is the password.
CREATE TABLE admin_credential (
    id         SMALLINT PRIMARY KEY,
    salt       VARCHAR(64)  NOT NULL,
    hash       VARCHAR(128) NOT NULL,
    iterations INT          NOT NULL,
    changed_at TIMESTAMPTZ  NOT NULL
);
