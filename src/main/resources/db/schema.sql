-- Digital EoI tables. Runs unchanged on H2 (laptop) and Oracle 19c (UAT).
-- One table per Annex II Part (part1 .. part6), extra tables where a Part has repeating rows.
-- Every Part table carries report_id: each quarter is its own frozen copy.
CREATE SEQUENCE eoi_seq START WITH 1 INCREMENT BY 1;
CREATE TABLE eoi_borrower (
    id       NUMERIC(18,0) PRIMARY KEY,
    cust_id  VARCHAR(20)   NOT NULL UNIQUE
);
CREATE TABLE eoi_report (
    id             NUMERIC(18,0) PRIMARY KEY,
    borrower_id    NUMERIC(18,0) NOT NULL REFERENCES eoi_borrower (id),
    report_quarter VARCHAR(8)    NOT NULL,
    status         VARCHAR(10)   NOT NULL,
    version        NUMERIC(9,0)  DEFAULT 0 NOT NULL,
    saved_parts    VARCHAR(6),
    submitted_by   VARCHAR(50),
    checked_by     VARCHAR(50),
    UNIQUE (borrower_id, report_quarter)
);
CREATE TABLE eoi_part1 (
    id                  NUMERIC(18,0) PRIMARY KEY,
    report_id           NUMERIC(18,0) NOT NULL UNIQUE REFERENCES eoi_report (id),
    borrower_name       VARCHAR(150),
    address             VARCHAR(500),
    constitution        VARCHAR(80),
    business_main       VARCHAR(200),
    group_affiliation   VARCHAR(200),
    associate_concerns  VARCHAR(1000),
    changes_shareholding VARCHAR(1000)
);
CREATE TABLE eoi_part1_director (
    id          NUMERIC(18,0) PRIMARY KEY,
    report_id   NUMERIC(18,0) NOT NULL REFERENCES eoi_report (id),
    person_name VARCHAR(150),
    designation VARCHAR(80),
    net_worth   NUMERIC(18,2),
    fin_key VARCHAR(600)
);
CREATE INDEX ix_part1_director ON eoi_part1_director (report_id);
CREATE TABLE eoi_part1_allied (
    id        NUMERIC(18,0) PRIMARY KEY,
    report_id NUMERIC(18,0) NOT NULL REFERENCES eoi_report (id),
    activity  VARCHAR(200)
);
CREATE INDEX ix_part1_allied ON eoi_part1_allied (report_id);
CREATE TABLE eoi_part1_bank (
    id        NUMERIC(18,0) PRIMARY KEY,
    report_id NUMERIC(18,0) NOT NULL REFERENCES eoi_report (id),
    bank_name VARCHAR(150)
);
CREATE INDEX ix_part1_bank ON eoi_part1_bank (report_id);
CREATE TABLE eoi_part2 (
    id                  NUMERIC(18,0) PRIMARY KEY,
    report_id           NUMERIC(18,0) NOT NULL UNIQUE REFERENCES eoi_report (id),
    irac                VARCHAR(30),
    internal_rating     VARCHAR(30),
    internal_narration  VARCHAR(1000),
    external_rating     VARCHAR(150),
    annual_report_as_on DATE
);
CREATE TABLE eoi_part3 (
    id           NUMERIC(18,0) PRIMARY KEY,
    report_id    NUMERIC(18,0) NOT NULL UNIQUE REFERENCES eoi_report (id),
    special_info VARCHAR(2000)
);
CREATE TABLE eoi_part3_facility (
    id                 NUMERIC(18,0) PRIMARY KEY,
    report_id          NUMERIC(18,0) NOT NULL REFERENCES eoi_report (id),
    account_no         VARCHAR(30),
    facility_type      VARCHAR(100),
    purpose            VARCHAR(200),
    facility_date      DATE,
    sanctioned_amount  NUMERIC(18,2),
    outstanding_amount NUMERIC(18,2),
    repayment_terms    VARCHAR(500),
    defaults_info      VARCHAR(500),
    fin_key VARCHAR(600)
);
CREATE INDEX ix_part3_facility ON eoi_part3_facility (report_id);
CREATE TABLE eoi_part3_security (
    id            NUMERIC(18,0) PRIMARY KEY,
    report_id     NUMERIC(18,0) NOT NULL REFERENCES eoi_report (id),
    facility_id   NUMERIC(18,0) NOT NULL REFERENCES eoi_part3_facility (id),
    security_type VARCHAR(20),
    description   VARCHAR(500),
    fin_key VARCHAR(600)
);
CREATE INDEX ix_part3_security ON eoi_part3_security (report_id);
CREATE INDEX ix_part3_security_fac ON eoi_part3_security (facility_id);
CREATE TABLE eoi_part4 (
    id                    NUMERIC(18,0) PRIMARY KEY,
    report_id             NUMERIC(18,0) NOT NULL REFERENCES eoi_report (id),
    line_code             VARCHAR(4)    NOT NULL,
    specify_text          VARCHAR(100),
    notional_amount       NUMERIC(18,2),
    weighted_avg_maturity NUMERIC(18,2),
    positive_mtm          NUMERIC(18,2),
    npa_amount            NUMERIC(18,2),
    restructured_amount   NUMERIC(18,2),
    restructuring_reasons VARCHAR(500),
    UNIQUE (report_id, line_code)
);
CREATE TABLE eoi_part5 (
    id         NUMERIC(18,0) PRIMARY KEY,
    report_id  NUMERIC(18,0) NOT NULL REFERENCES eoi_report (id),
    currency   VARCHAR(10),
    short_long NUMERIC(18,2),
    short_short NUMERIC(18,2),
    long_long  NUMERIC(18,2),
    long_short NUMERIC(18,2)
);
CREATE INDEX ix_part5 ON eoi_part5 (report_id);
-- Part VI: the six grades printed on the form (g_*), and the maker's choice for each guideline
-- point (GOOD, SATISFACTORY, BELOW_PAR or OTHER, with the text for OTHER).
CREATE TABLE eoi_part6 (
    id NUMERIC(18,0) PRIMARY KEY,
    report_id NUMERIC(18,0) NOT NULL UNIQUE REFERENCES eoi_report (id),
    g_funded VARCHAR(12), g_contingent VARCHAR(12), g_covenants VARCHAR(12),
    g_systems VARCHAR(12), g_management VARCHAR(12), g_overall VARCHAR(12),
    od_times VARCHAR(12), od_times_other VARCHAR(100),
    od_period VARCHAR(12), od_period_other VARCHAR(100),
    od_extent VARCHAR(12), od_extent_other VARCHAR(100),
    cg_defaults VARCHAR(12), cg_defaults_other VARCHAR(100),
    cg_period VARCHAR(12), cg_period_other VARCHAR(100),
    dv_overdue30 VARCHAR(12), dv_overdue30_other VARCHAR(100),
    dv_overdue90 VARCHAR(12), dv_overdue90_other VARCHAR(100),
    dv_restructured VARCHAR(12), dv_restructured_other VARCHAR(100),
    cov_stock VARCHAR(12), cov_stock_other VARCHAR(100),
    cov_charge VARCHAR(12), cov_charge_other VARCHAR(100),
    sys_inventory VARCHAR(12), sys_inventory_other VARCHAR(100),
    sys_receivables VARCHAR(12), sys_receivables_other VARCHAR(100),
    sys_resources VARCHAR(12), sys_resources_other VARCHAR(100),
    sys_information VARCHAR(12), sys_information_other VARCHAR(100),
    mg_integrity VARCHAR(12), mg_integrity_other VARCHAR(100),
    mg_expertise VARCHAR(12), mg_expertise_other VARCHAR(100),
    mg_track VARCHAR(12), mg_track_other VARCHAR(100)
);
-- Who did what: workflow steps and every value changed. Rows are only ever added.
CREATE TABLE eoi_audit (
    id         NUMERIC(18,0) PRIMARY KEY,
    report_id  NUMERIC(18,0) REFERENCES eoi_report (id),   -- empty for sign-in and sign-out
    action     VARCHAR(20)   NOT NULL,
    actor_id   VARCHAR(50)   NOT NULL,
    actor_role VARCHAR(10)   NOT NULL,
    field_name VARCHAR(250),
    old_value  VARCHAR(2000),
    new_value  VARCHAR(2000),
    remarks    VARCHAR(500),
    created_at TIMESTAMP     NOT NULL
);
CREATE INDEX ix_audit_report ON eoi_audit (report_id);
