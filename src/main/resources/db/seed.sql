-- Sample data for the laptop (H2) and Docker Oracle only. Never run on a bank database.
-- Ids from 900000 so they never meet the sequence.
INSERT INTO eoi_finacle_data (cust_id, record_type, borrower_name, address, constitution, irac, internal_rating, internal_narration, external_rating) VALUES ('100200301', 'CUSTOMER', 'Sample Steels Ltd', '12 Sample Road, Kolkata 700001', 'Public Limited Company', 'Standard', 'A', 'Conduct satisfactory.', 'CRISIL A (stable)');
INSERT INTO eoi_finacle_data (cust_id, record_type, borrower_name, address, constitution, irac, internal_rating, internal_narration, external_rating) VALUES ('100200302', 'CUSTOMER', 'Sample Textiles Pvt Ltd', '8 Sample Lane, Howrah 711101', 'Private Limited Company', 'Standard', 'BBB', 'Stock statements received in time.', NULL);
INSERT INTO eoi_finacle_data (cust_id, record_type, borrower_name, address, constitution, irac, internal_rating, internal_narration, external_rating) VALUES ('100200303', 'CUSTOMER', 'Sample Infra Corp', '5 Sample Road, Kolkata 700005', 'Public Limited Company', 'Standard', 'AA', 'Conduct satisfactory.', 'CRISIL AA (stable)');
INSERT INTO eoi_finacle_data (cust_id, record_type, borrower_name, address, constitution, irac, internal_rating, internal_narration, external_rating) VALUES ('100200304', 'CUSTOMER', 'Sample Logistics LLP', '3 Sample Road, Kolkata 700003', 'Limited Liability Partnership', 'SMA-0', 'BBB', 'Monitoring enhanced.', 'CRISIL BBB (stable)');
INSERT INTO eoi_finacle_data (cust_id, record_type, person_name, designation) VALUES ('100200301', 'DIRECTOR', 'Sample Director One', 'Managing Director');
INSERT INTO eoi_finacle_data (cust_id, record_type, person_name, designation) VALUES ('100200301', 'DIRECTOR', 'Sample Director Two', 'Director');
INSERT INTO eoi_finacle_data (cust_id, record_type, person_name, designation) VALUES ('100200304', 'DIRECTOR', 'Sample Partner Three', 'Partner');
INSERT INTO eoi_finacle_data (cust_id, record_type, account_no, facility_type, facility_date, sanctioned_amount, outstanding_amount, repayment_terms) VALUES ('100200301', 'FACILITY', '00310001', 'Term Loan', DATE '2023-06-15', 200000000, 142500000, 'Quarterly instalments');
INSERT INTO eoi_finacle_data (cust_id, record_type, account_no, facility_type, facility_date, sanctioned_amount, outstanding_amount, repayment_terms) VALUES ('100200301', 'FACILITY', '00310002', 'Cash Credit', DATE '2024-04-02', 50000000, 40000000, 'Repayable on demand');
INSERT INTO eoi_finacle_data (cust_id, record_type, account_no, facility_type, facility_date, sanctioned_amount, outstanding_amount, repayment_terms) VALUES ('100200302', 'FACILITY', '00320001', 'Term Loan', DATE '2022-09-12', 75000000, 74200000, 'Monthly instalments');
INSERT INTO eoi_finacle_data (cust_id, record_type, account_no, facility_type, facility_date, sanctioned_amount, outstanding_amount, repayment_terms) VALUES ('100200303', 'FACILITY', '00330001', 'Term Loan', DATE '2022-02-10', 600000000, 588000000, 'Quarterly instalments');
INSERT INTO eoi_finacle_data (cust_id, record_type, account_no, facility_type, facility_date, sanctioned_amount, outstanding_amount, repayment_terms) VALUES ('100200304', 'FACILITY', '00340001', 'Term Loan', DATE '2023-11-20', 120000000, 96100000, 'Monthly instalments');
INSERT INTO eoi_finacle_data (cust_id, record_type, account_no, security_type, description) VALUES ('100200301', 'SECURITY', '00310001', 'PRIMARY', 'Factory land and building');
INSERT INTO eoi_finacle_data (cust_id, record_type, account_no, security_type, description) VALUES ('100200301', 'SECURITY', '00310001', 'GUARANTEE', 'Personal guarantee of promoter director');
INSERT INTO eoi_finacle_data (cust_id, record_type, account_no, security_type, description) VALUES ('100200304', 'SECURITY', '00340001', 'CASH_FLOW', 'Assignment of transport receivables');
INSERT INTO eoi_borrower VALUES (900001, '100200303');
INSERT INTO eoi_report VALUES (900001, 900001, 'Q3FY2627', 'SUBMITTED', 1, '123456', 'DEMO-MAKER', NULL);
INSERT INTO eoi_part1 (id, report_id, borrower_name, address, constitution, business_main) VALUES (900001, 900001, 'Sample Infra Corp', '5 Sample Road, Kolkata 700005', 'Public Limited Company', 'Infrastructure');
INSERT INTO eoi_part3_facility (id, report_id, account_no, facility_type, sanctioned_amount, outstanding_amount) VALUES (900001, 900001, '00330001', 'Term Loan', 600000000, 588000000);
INSERT INTO eoi_borrower VALUES (900002, '100200304');
INSERT INTO eoi_report VALUES (900002, 900002, 'Q2FY2627', 'APPROVED', 1, '123456', 'DEMO-MAKER', 'DEMO-CHECKER');
INSERT INTO eoi_part1 (id, report_id, borrower_name, address, constitution, business_main, group_affiliation) VALUES (900002, 900002, 'Sample Logistics LLP', '3 Sample Road, Kolkata 700003', 'Limited Liability Partnership', 'Logistics services', 'Sample Group');
INSERT INTO eoi_part1_bank VALUES (900001, 900002, 'Sample State Bank');
INSERT INTO eoi_part3_facility (id, report_id, account_no, facility_type, purpose, sanctioned_amount, outstanding_amount) VALUES (900002, 900002, '00340001', 'Term Loan', 'Fleet expansion', 120000000, 101000000);
