-- Lab schemas are added per experiment (V2__excel_lab.sql, V3__event_lab.sql, ...)
CREATE TABLE lab_run (
    id          BIGSERIAL PRIMARY KEY,
    lab         VARCHAR(50)  NOT NULL,
    variant     VARCHAR(20)  NOT NULL,  -- BEFORE / AFTER
    started_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    metrics     JSONB        NOT NULL
);
