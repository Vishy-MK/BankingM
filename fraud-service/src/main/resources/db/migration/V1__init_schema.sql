-- Fraud-service keeps its own copy of the minimal transaction facts it needs
-- for velocity checks, learned entirely from Kafka events. It never queries
-- ledger-service's database directly - service boundaries are respected via
-- events only.
CREATE TABLE observed_transactions (
    id              BIGSERIAL PRIMARY KEY,
    transaction_id  BIGINT      NOT NULL,
    account_number  VARCHAR(20) NOT NULL,
    amount_minor    BIGINT      NOT NULL,
    occurred_at     TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_observed_transactions_account_time ON observed_transactions (account_number, occurred_at);

CREATE TABLE fraud_alerts (
    id              BIGSERIAL PRIMARY KEY,
    transaction_id  BIGINT      NOT NULL,
    account_number  VARCHAR(20) NOT NULL,
    flagged         BOOLEAN     NOT NULL,
    risk_score      INT         NOT NULL,
    reason          VARCHAR(500),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_fraud_alerts_account_number ON fraud_alerts (account_number);
