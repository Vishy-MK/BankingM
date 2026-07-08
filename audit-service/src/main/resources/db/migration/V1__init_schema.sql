-- Append-only, hash-chained audit log. Each row's `record_hash` commits to
-- the previous row's hash plus this row's content, so altering or deleting
-- any historical row is detectable: recomputing the chain from the genesis
-- hash will no longer match the stored hashes from that point forward.
CREATE TABLE audit_log (
    id              BIGSERIAL PRIMARY KEY,
    event_type      VARCHAR(100) NOT NULL,
    aggregate_id    VARCHAR(100) NOT NULL,
    payload         JSONB        NOT NULL,
    prev_hash       CHAR(64)     NOT NULL,
    record_hash     CHAR(64)     NOT NULL UNIQUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_log_aggregate_id ON audit_log (aggregate_id);

-- Single-row table whose lock serializes concurrent appenders so the hash
-- chain has a well-defined, non-racy "next prev_hash" at all times.
CREATE TABLE audit_chain_head (
    id          SMALLINT PRIMARY KEY DEFAULT 1,
    last_hash   CHAR(64) NOT NULL,
    CONSTRAINT single_row CHECK (id = 1)
);

INSERT INTO audit_chain_head (id, last_hash)
VALUES (1, REPEAT('0', 64));
