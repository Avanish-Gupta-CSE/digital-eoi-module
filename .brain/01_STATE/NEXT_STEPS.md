# NEXT_STEPS

1. Owner tries the application (H2): `JAVA_HOME=<jdk 25> mvn spring-boot:run -Dspring-boot.run.profiles=h2`, open `http://localhost:8082/`.
2. Get answers to the open questions at the end of `FIELD_SOURCE_MAP.md`.
3. DIT: agree the Finacle table (`src/main/resources/db/schema-finacle.sql`) and the refresh frequency.
4. Deploy to UAT (`../03_SYSTEM/Deploy_UAT.md`) and test on Oracle 19c.
5. Real SSO token and HRMS check in UAT.
6. Not yet done from the review: borrowers without a report are not on the dashboard; a report created by mistake cannot be cancelled; the Excel file does not show Customer ID, quarter or position date; dashboard search ignores the status tile.
