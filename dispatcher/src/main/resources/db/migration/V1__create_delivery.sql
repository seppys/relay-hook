CREATE TABLE delivery (
    id               uuid         PRIMARY KEY,
    event_id         uuid         NOT NULL,
    subscription_id  uuid         NOT NULL,
    url              varchar(2000) NOT NULL,
    event_type       varchar(200) NOT NULL,
    event_payload    text         NOT NULL,
    status           varchar(20)  NOT NULL,
    attempts         integer      NOT NULL,
    next_attempt_at  timestamptz,
    CONSTRAINT uq_delivery_event_subscription UNIQUE (event_id, subscription_id)
);

CREATE INDEX idx_delivery_due ON delivery (next_attempt_at) WHERE status = 'PENDING';
