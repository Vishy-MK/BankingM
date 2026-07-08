-- Real banks never let a transfer go to an arbitrary account: the payee
-- must first be added as a beneficiary, OTP-verified, and then wait out a
-- cooling-off period before it can actually receive money (this window is
-- the single biggest deterrent against "add beneficiary, drain account"
-- account-takeover fraud).
CREATE TABLE beneficiaries (
    id                          BIGSERIAL PRIMARY KEY,
    owner_account_number        VARCHAR(20)  NOT NULL,
    beneficiary_account_number  VARCHAR(20)  NOT NULL,
    nickname                    VARCHAR(100),
    status                      VARCHAR(20)  NOT NULL,
    daily_limit_minor           BIGINT       NOT NULL,
    otp_code                    VARCHAR(10),
    otp_expires_at              TIMESTAMPTZ,
    verified_at                 TIMESTAMPTZ,
    active_at                   TIMESTAMPTZ,
    created_at                  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_beneficiary_pair UNIQUE (owner_account_number, beneficiary_account_number)
);

CREATE INDEX idx_beneficiaries_owner ON beneficiaries (owner_account_number);
