-- The one table the application reads Finacle values from. DIT is to create it (table or view)
-- in UAT; on the H2 profile it holds sample rows. One customer has several rows:
--   record_type CUSTOMER (one row) : borrower_name .. external_rating
--   record_type DIRECTOR (per person) : person_name, designation
--   record_type FACILITY (per account) : account_no, facility_type .. repayment_terms
--   record_type SECURITY (per security) : account_no, security_type (PRIMARY, COLLATERAL,
--                                         GUARANTEE, CASH_FLOW), description
-- outstanding_amount: a debit balance is positive; a negative value means the account is in credit.
CREATE TABLE eoi_finacle_data (
    cust_id            VARCHAR(20) NOT NULL,
    record_type        VARCHAR(10) NOT NULL,
    account_no         VARCHAR(30),
    borrower_name      VARCHAR(150),
    address            VARCHAR(500),
    constitution       VARCHAR(80),
    irac               VARCHAR(30),
    internal_rating    VARCHAR(30),
    internal_narration VARCHAR(1000),
    external_rating    VARCHAR(150),
    person_name        VARCHAR(150),
    designation        VARCHAR(80),
    facility_type      VARCHAR(100),
    facility_date      DATE,
    sanctioned_amount  NUMERIC(18,2),
    outstanding_amount NUMERIC(18,2),
    repayment_terms    VARCHAR(500),
    security_type      VARCHAR(20),
    description        VARCHAR(500)
);
CREATE INDEX ix_finacle_data ON eoi_finacle_data (cust_id, record_type);
