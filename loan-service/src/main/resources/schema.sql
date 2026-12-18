CREATE TABLE IF NOT EXISTS customers (
    account_no     VARCHAR(10) PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    birth_date     DATE NOT NULL,
    monthly_income NUMERIC(18,2) NOT NULL
);
CREATE TABLE IF NOT EXISTS loans (
    id          BIGSERIAL PRIMARY KEY,
    account_no  VARCHAR(10) NOT NULL REFERENCES customers,
    amount      NUMERIC(18,2) NOT NULL,
    tenor_month INT NOT NULL,
    installment NUMERIC(18,2) NOT NULL,
    purpose     VARCHAR(100) NOT NULL,
    status      VARCHAR(10) NOT NULL,
    reasons     VARCHAR(500),
    created_at  TIMESTAMP NOT NULL DEFAULT LOCALTIMESTAMP
);

CREATE SEQUENCE IF NOT EXISTS seq_loan_no;
ALTER TABLE loans ADD COLUMN IF NOT EXISTS loan_no VARCHAR(20) UNIQUE
    DEFAULT 'LN-' || TO_CHAR(CURRENT_DATE, 'YYYYMMDD') || '-' ||
            LPAD(nextval('seq_loan_no')::text, 6, '0');
