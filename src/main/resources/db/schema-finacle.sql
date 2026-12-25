-- What the application reads from Finacle. DIT is to create these as tables or views in UAT;
-- the names and columns here are our proposal. On the H2 profile they hold sample rows.
CREATE TABLE eoi_fin_customer (
    cust_id            VARCHAR(20) PRIMARY KEY,
    borrower_name      VARCHAR(150),
    address            VARCHAR(500),
    constitution       VARCHAR(80),
    irac               VARCHAR(30),
    internal_rating    VARCHAR(30),
    internal_narration VARCHAR(1000),
    external_rating    VARCHAR(150)
);
CREATE TABLE eoi_fin_director (
    cust_id     VARCHAR(20) NOT NULL,
    person_name VARCHAR(150) NOT NULL,
    designation VARCHAR(80)
);
CREATE TABLE eoi_fin_facility (
    cust_id            VARCHAR(20) NOT NULL,
    account_no         VARCHAR(30) NOT NULL,
    facility_type      VARCHAR(100),
    facility_date      DATE,
    sanctioned_amount  NUMERIC(18,2),
    outstanding_amount NUMERIC(18,2),
    repayment_terms    VARCHAR(500)
);
CREATE TABLE eoi_fin_security (
    cust_id       VARCHAR(20) NOT NULL,
    account_no    VARCHAR(30) NOT NULL,
    security_type VARCHAR(20),
    description   VARCHAR(500)
);
