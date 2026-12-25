# CURRENT_STATE

Last updated: 2026-12-25 (application rebuilt, Decision 028). The code is the truth; how it is laid out: `../03_SYSTEM/Architecture.md`.

## What works
Java 25, Spring Boot 4.1.3, WAR, JSP, JdbcTemplate, no new dependency.
Maker: create a report by Customer ID (previous quarter carried forward, Finacle values filled), enter Parts I-VI, fetch Finacle again, submit.
Checker: approve, return with a reason, re-open with a reason. Every value change and step is in `eoi_audit`.
Report in the Annex II layout on screen, printed to PDF, and as `.xlsx`.

## Verified 2026-12-25
- Full code and functionality review done; its 12 bugs are fixed (Decision 030), each with a test.
- The review's smaller points are also done (Decision 031).
- `mvn test` 43 passing on Java 25; the 21 application tests also pass against Oracle (Docker `oracle-free`, 23ai line, **not 19c**).
- Browser run of the whole flow on H2 and Oracle, no script or HTTP errors; the whole flow also on external Tomcat 11.0.30 with Oracle; `dev-start.sh --reset` passes; guardrails pass.
- Not verified: Oracle 19c, real HRMS / SSO, a real Finacle table. Deploy steps: `../03_SYSTEM/Deploy_UAT.md`.

## Added 2026-12-25 (Decision 029)
Sign-in rules of UcoRealtyStaff, sign-in and download trail, bank letterhead with Maker / Checker sign-off and page numbers on the PDF, standard banking wording. HRMS query tried on Oracle against tables shaped like Realty's mock HRMS, **not the real HRMS**.

## Limits to know
- Finacle is read from one table, `eoi_finacle_data`, whose columns are **our proposal** (`db/schema-finacle.sql`). H2 holds sample rows.
- Reports are filled at branches. By the owner's decision, any maker or checker can see every branch's reports for now. A report does not store the branch SOL.
- Overdue = not approved `eoi.due-days` (45, our placeholder) after quarter end.
- The old Rs 5 crore dashboard filter is gone: every report created is listed.
- The schema is new. A database holding the old tables must be recreated (`dev-start.sh --reset` on Docker).
