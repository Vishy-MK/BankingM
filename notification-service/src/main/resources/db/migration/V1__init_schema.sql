CREATE TABLE notifications (
    id              BIGSERIAL PRIMARY KEY,
    account_number  VARCHAR(20)  NOT NULL,
    channel         VARCHAR(10)  NOT NULL,
    type            VARCHAR(30)  NOT NULL,
    transaction_id  BIGINT       NOT NULL,
    subject         VARCHAR(200) NOT NULL,
    body            TEXT         NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    -- Kafka delivers at-least-once; this constraint makes re-processing the
    -- same event (e.g. after a consumer restart before offset commit) a
    -- no-op instead of a duplicate notification to the customer.
    CONSTRAINT uq_notification_dedupe UNIQUE (transaction_id, type, channel)
);

CREATE INDEX idx_notifications_account_number ON notifications (account_number);
