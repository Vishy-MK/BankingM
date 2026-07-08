CREATE TABLE loans (
    id                  BIGSERIAL PRIMARY KEY,
    account_number      VARCHAR(20)  NOT NULL,
    loan_type           VARCHAR(20)  NOT NULL,
    principal_minor     BIGINT       NOT NULL,
    annual_rate_bps     INT          NOT NULL,
    term_months         INT          NOT NULL,
    status              VARCHAR(20)  NOT NULL,
    credit_score        INT          NOT NULL,
    risk_reason         VARCHAR(500),
    emi_minor           BIGINT,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    decided_at          TIMESTAMPTZ
);

CREATE INDEX idx_loans_account_number ON loans (account_number);

CREATE TABLE loan_payments (
    id                  BIGSERIAL PRIMARY KEY,
    loan_id             BIGINT       NOT NULL REFERENCES loans (id),
    installment_number  INT          NOT NULL,
    due_date            DATE         NOT NULL,
    principal_minor     BIGINT       NOT NULL,
    interest_minor      BIGINT       NOT NULL,
    total_minor         BIGINT       NOT NULL,
    status              VARCHAR(20)  NOT NULL,
    paid_at             TIMESTAMPTZ,
    CONSTRAINT uq_loan_installment UNIQUE (loan_id, installment_number)
);

CREATE INDEX idx_loan_payments_loan_id ON loan_payments (loan_id);
