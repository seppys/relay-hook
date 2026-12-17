DROP INDEX idx_outbox_pending;

ALTER TABLE outbox DROP COLUMN sent_at;

CREATE INDEX idx_outbox_created_at ON outbox (created_at);
