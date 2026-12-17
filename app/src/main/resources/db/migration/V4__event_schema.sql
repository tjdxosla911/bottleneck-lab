-- Lab 1: limited-stock event (fake data)
CREATE TABLE event_product (
    id     BIGSERIAL    PRIMARY KEY,
    name   VARCHAR(100) NOT NULL,
    price  INTEGER      NOT NULL,
    stock  INTEGER      NOT NULL
);

CREATE TABLE event_order (
    id          BIGSERIAL   PRIMARY KEY,
    product_id  BIGINT      NOT NULL REFERENCES event_product (id),
    user_id     VARCHAR(50) NOT NULL,
    variant     VARCHAR(10) NOT NULL,
    created_at  TIMESTAMP   NOT NULL
);

CREATE INDEX idx_event_order_product ON event_order (product_id, variant);

INSERT INTO event_product (name, price, stock) VALUES ('[선착순 100개] 한정판 운동화', 99000, 100);
