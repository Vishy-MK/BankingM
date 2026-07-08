-- Enriches accounts with the fields a real account-opening flow needs.
-- owner_email is a denormalized reference to auth-service's User by email
-- (not a foreign key - services own their data independently; this is the
-- standard microservices trade-off of duplicating a stable identifier
-- instead of joining across service boundaries).
ALTER TABLE accounts
    ADD COLUMN owner_email      VARCHAR(255) NOT NULL DEFAULT '',
    ADD COLUMN account_type     VARCHAR(10)  NOT NULL DEFAULT 'CHECKING',
    ADD COLUMN routing_number   VARCHAR(9)   NOT NULL DEFAULT '021000021',
    ADD COLUMN interest_rate_bps INT         NOT NULL DEFAULT 0,
    ADD COLUMN daily_limit_minor BIGINT      NOT NULL DEFAULT 500000;

CREATE INDEX idx_accounts_owner_email ON accounts (owner_email);
