-- The full card number (PAN) is never persisted. Only a masked display
-- value ("**** **** **** 1234") and a SHA-256 hash (for uniqueness checks)
-- are stored, mirroring how a real issuer keeps PANs out of application
-- databases entirely (PCI-DSS scope reduction).
CREATE TABLE cards (
    id                BIGSERIAL PRIMARY KEY,
    account_number    VARCHAR(20) NOT NULL,
    card_number_mask  VARCHAR(20) NOT NULL,
    card_number_hash  VARCHAR(64) NOT NULL UNIQUE,
    card_type         VARCHAR(10) NOT NULL,
    status            VARCHAR(10) NOT NULL,
    pin_hash           VARCHAR(100) NOT NULL,
    daily_limit_minor  BIGINT      NOT NULL,
    replaced_by_card_id BIGINT REFERENCES cards (id),
    issued_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at         TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_cards_account_number ON cards (account_number);
