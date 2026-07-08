-- Core ledger schema. Balance on `accounts` is a cached projection maintained
-- transactionally alongside the append-only `journal_entries`, which is the
-- source of truth for double-entry bookkeeping (every transaction's entries
-- must sum to zero).

CREATE TABLE accounts (
    id              BIGSERIAL PRIMARY KEY,
    account_number  VARCHAR(20) NOT NULL UNIQUE,
    currency        VARCHAR(3)  NOT NULL,
    balance_minor   BIGINT      NOT NULL DEFAULT 0,
    version         BIGINT      NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE transactions (
    id               BIGSERIAL PRIMARY KEY,
    idempotency_key  VARCHAR(100) NOT NULL UNIQUE,
    from_account_id  BIGINT REFERENCES accounts (id),
    to_account_id    BIGINT REFERENCES accounts (id),
    amount_minor     BIGINT       NOT NULL,
    currency         VARCHAR(3)   NOT NULL,
    status           VARCHAR(20)  NOT NULL,
    failure_reason   VARCHAR(255),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Append-only. No UPDATE/DELETE path is exposed anywhere in the app layer.
CREATE TABLE journal_entries (
    id              BIGSERIAL PRIMARY KEY,
    transaction_id  BIGINT      NOT NULL REFERENCES transactions (id),
    account_id      BIGINT      NOT NULL REFERENCES accounts (id),
    entry_type      VARCHAR(6)  NOT NULL CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    amount_minor    BIGINT      NOT NULL CHECK (amount_minor > 0),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_journal_entries_account_id ON journal_entries (account_id);
CREATE INDEX idx_journal_entries_transaction_id ON journal_entries (transaction_id);

-- Transactional outbox: written in the same DB transaction as the ledger
-- mutation, then relayed to Kafka by a separate poller, avoiding the
-- dual-write problem between Postgres and Kafka.
CREATE TABLE outbox_events (
    id              BIGSERIAL PRIMARY KEY,
    aggregate_type  VARCHAR(50)  NOT NULL,
    aggregate_id    VARCHAR(50)  NOT NULL,
    event_type      VARCHAR(50)  NOT NULL,
    payload         JSONB        NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ
);

CREATE INDEX idx_outbox_unpublished ON outbox_events (created_at) WHERE published_at IS NULL;
