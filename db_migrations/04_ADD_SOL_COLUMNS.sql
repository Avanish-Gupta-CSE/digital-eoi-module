-- For a schema created before the SOL columns existed. A new schema gets them from 01.
-- eoi_borrower.sol_id is the branch that handles the borrower; a borrower without it is shown to nobody.
ALTER TABLE eoi_borrower ADD (sol_id VARCHAR2(4));
ALTER TABLE eoi_audit_log ADD (sol_id VARCHAR2(4));
