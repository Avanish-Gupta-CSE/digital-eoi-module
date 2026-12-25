# Architecture (as built, 2026-12-25)

## One description of the form
`report/Form.java` lists every Annex II section and field (type, source F / FM / M, table, Finacle query).
From it follow: the entry screens, validation, change history, carry-forward and Finacle fetch.
`report/Annex2.java` lays the data out as RBI prints it; the screen, PDF and Excel all draw those blocks.

| File | Job |
|---|---|
| `report/Form.java` | the fields |
| `report/Store.java` | generic read, check, save-with-diff |
| `report/ReportService.java` | roles, states, create, fetch, audit |
| `report/ReportController.java` | routes |
| `report/Annex2.java`, `Xlsx.java` | report layout, Excel |
| `web/SecurityFilter.java` | security headers, form token, sign-in required |
| `auth/` | SSO token, HRMS posting and role, dev OTP, sign-in trail |
| `WEB-INF/jsp`, `WEB-INF/tags` | 5 pages, 5 tags |

## Tables
```mermaid
erDiagram
    eoi_borrower ||--o{ eoi_report : "one per quarter"
    eoi_report ||--|| eoi_part1 : "bio data"
    eoi_report ||--o{ eoi_part1_director : ""
    eoi_report ||--o{ eoi_part1_allied : ""
    eoi_report ||--o{ eoi_part1_bank : ""
    eoi_report ||--|| eoi_part2 : ""
    eoi_report ||--|| eoi_part3 : "special information"
    eoi_report ||--o{ eoi_part3_facility : ""
    eoi_part3_facility ||--o{ eoi_part3_security : ""
    eoi_report ||--o{ eoi_part4 : "7 fixed lines"
    eoi_report ||--o{ eoi_part5 : "per currency"
    eoi_report ||--|| eoi_part6 : "6 grades and guide points"
    eoi_report ||--o{ eoi_audit : "history"
```
Directors and partners: one table, one row per person, net worth on the same row.
Every Part table has `report_id`, so an approved quarter never changes when a later one is edited.

## Writing
One route saves a whole Part. In one transaction: role check, then `claim` (`UPDATE eoi_report ... WHERE version = ? AND status IN ('DRAFT','RETURNED')`), then rows are compared and written, each difference audited.
A stale tab or a locked report is refused.

## Finacle
One table, `eoi_finacle_data` (`db/schema-finacle.sql`), keyed on Customer ID with `record_type` CUSTOMER, DIRECTOR, FACILITY or SECURITY; DIT to provide it as a table or view.
If DIT's shape differs, only the five queries in `report/Form.java` change.
A fetch replaces Finacle values (matched by director name, account number) and keeps typed ones. It is in the history.
