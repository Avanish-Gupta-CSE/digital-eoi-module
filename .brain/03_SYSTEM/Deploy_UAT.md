# Deploying to UAT

Needs JDK 25, external Tomcat 11, Oracle.

1. DBA runs `src/main/resources/db/schema.sql` in the application's schema. **Never run `seed.sql` on a bank database.**
2. DIT provides `eoi_finacle_data` (shape: `db/schema-finacle.sql`, read access only). Until then, run that file to create it empty; values are then typed by hand.
3. The database user also needs read access to `HRMS_DBA.employee_contact_details` and `employee_tenure` (login).
4. Server variables (Windows system variables, or `bin/setenv`): `EOI_DB_URL`, `EOI_DB_USER`, `EOI_DB_PASSWORD`, `SSO_ENC_KEY` (the bank key as plain text, 16/24/32 characters), `SESSION_COOKIE_SECURE=true` (HTTPS). Leave `DEV_LOGIN_ENABLED` unset. If the server team cannot set variables, edit `application.properties` in your build copy only; never commit a password or key.
   Ask the bank to register `/DigitalEoiStaff/entry` in the SSO portal.
5. In `conf/server.xml`, set `maxParameterCount="5000"` on the Connector (default 1000 is too small for a large Part III).
6. `mvn clean package`, then copy `target/DigitalEoiStaff.war` to `webapps/`.
7. Check: a signed-out visit goes to the sign-in page; an officer arrives by SSO with the right role (Scale 3 and below maker, 4 and above checker); create, submit, approve one report.

Tried on 2026-12-25: Tomcat 11.0.30 + Oracle 23ai line. Not tried: Oracle 19c, the bank's SSO, HRMS.
