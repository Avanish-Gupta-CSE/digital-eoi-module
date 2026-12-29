-- MOCK branch_master for the LOCAL Docker Oracle only. UAT and production have the
-- bank's real MHRMS_DBA.branch_master: never run this there.
-- Run as SYSTEM (scripts/dev-start.sh does it when the table is missing).
-- MHRMS_DBA is created without a password, so nobody can sign in as it.

DECLARE
    v_count NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_count FROM all_users WHERE username = 'MHRMS_DBA';
    IF v_count = 0 THEN
        EXECUTE IMMEDIATE 'CREATE USER mhrms_dba NO AUTHENTICATION QUOTA UNLIMITED ON users';
    END IF;
END;
/

CREATE TABLE mhrms_dba.branch_master (
    SOL_ID      VARCHAR2(4)   NOT NULL PRIMARY KEY,
    SOL_DESC    VARCHAR2(100),
    REGION_NAME VARCHAR2(50),
    STATUS_FLAG CHAR(1)
);

INSERT INTO mhrms_dba.branch_master VALUES ('0101', 'Test Main Branch', 'Kolkata', 'V');
INSERT INTO mhrms_dba.branch_master VALUES ('0202', 'Test City Branch', 'Patna', 'V');
INSERT INTO mhrms_dba.branch_master VALUES ('0303', 'Test Closed Branch', 'Patna', 'C');
INSERT INTO mhrms_dba.branch_master VALUES ('0810', 'Test Branch 0810', 'Patna', 'V');
COMMIT;
