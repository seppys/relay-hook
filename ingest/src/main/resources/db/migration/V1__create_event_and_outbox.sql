CREATE TABLE event (
    id               uuid         PRIMARY KEY,
    client_id        uuid         NOT NULL,
    type             varchar(200) NOT NULL,
    payload          text         NOT NULL,
    idempotency_key  varchar(200) NOT NULL,
    received_at      timestamptz  NOT NULL,
    CONSTRAINT uq_event_client_idempotency_key UNIQUE (client_id, idempotency_key)
);

CREATE TABLE outbox (
    id          uuid        PRIMARY KEY,
    event_id    uuid        NOT NULL REFERENCES event (id),
    created_at  timestamptz NOT NULL,
    sent_at     timestamptz
);

CREATE INDEX idx_outbox_pending ON outbox (created_at) WHERE sent_at IS NULL;
