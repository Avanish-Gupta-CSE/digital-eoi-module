# Design proposal: screens, tables, plan (2026-12-24)

**Status: proposed, not yet approved by the owner. No application code changed.**
Clickable mockup (open in a browser): `EoI_UI_Mockup.html`. Sample data only.
Field sources: `../../01_STATE/FIELD_SOURCE_MAP.md`. Part VI options: `../PartVI_Dropdowns.md`.

## Screens
1. **Dashboard:** status counts, search by name / Customer ID, completion bar, "New report by Customer ID".
2. **Data entry:** one Part at a time with a side list and ticks; source badge on each field; rows added / removed for directors, activities, banks, facilities, securities, derivatives, currencies; bottom bar (refresh from Finacle, save, next, submit).
3. **Part VI:** colour-and-word choice cards per sub-point, "Other" with text, then the maker picks the item's final grade.
4. **Report:** read-only page in the Annex II layout (same parts, order, labels, Rs. in crore). PDF by browser print; Excel as `.xlsx` in the same layout (today: CSV only; `.xlsx` needs a library such as Apache POI, to be agreed).

Entry screens are for convenience; only screen 4 must match the RBI format.

## Problem in the current tables
Part I data (address, constitution, activity, directors, allied activities, banks) is stored per **borrower**, not per **quarter**.
Editing it in a new quarter changes what an already approved report shows. **Fix first:** copy these onto the report, so each quarter is a frozen record.

## Proposed ER
```mermaid
erDiagram
    eoi_borrower ||--o{ eoi_report : "one per quarter"
    eoi_report ||--o{ eoi_report_director : has
    eoi_report ||--o{ eoi_report_allied : has
    eoi_report ||--o{ eoi_report_bank : has
    eoi_report ||--o{ eoi_facility : has
    eoi_facility ||--o{ eoi_facility_security : has
    eoi_report ||--o{ eoi_derivative : has
    eoi_report ||--o{ eoi_currency_position : has
    eoi_report ||--o{ eoi_report_conduct : "Part VI sub-points"
    eoi_report ||--o{ eoi_report_experience : "Part VI final grades"
    eoi_report ||--o{ eoi_audit_log : "status changes"
    eoi_report ||--o{ eoi_field_change : "value edits"
    eoi_borrower { number id PK
        string cust_id UK }
    eoi_report { number id PK
        number borrower_id FK
        string report_quarter
        string status
        string bio_data_and_part_II_columns }
    eoi_report_director { number id PK
        number report_id FK
        string person_name
        string designation
        number net_worth "manual"
        string source }
    eoi_facility_security { number id PK
        number facility_id FK
        string security_type "4 types"
        string description }
    eoi_report_conduct { number id PK
        number report_id FK
        string param_code
        string choice "GOOD SATISFACTORY BELOW_PAR OTHER"
        string other_text }
    eoi_field_change { number id PK
        number report_id FK
        string field_name
        string old_value
        string new_value
        string changed_by
        timestamp changed_at }
```

- Directors / partners: **one table, one row per person**, net worth on the same row. A Finacle refresh must keep typed net worth.
- `eoi_report_conduct` replaces `eoi_report_rubric`; the auto-grading service goes.
- `eoi_facility` gains the account number, to match rows on refresh.

## Finacle table (to be made by DIT)
As told to the owner: DIT will create a table holding every value to fetch. A customer has many directors, facilities and securities, so ask for **four** tables or views, not one flat one:

| Table | One row per | Columns |
|---|---|---|
| customer | Customer ID | name, address, constitution, IRAC, internal rating, narration, external rating, as-of date |
| director | person | cust_id, name, designation |
| facility | account | cust_id, account_no, facility type, sanction date, sanctioned, outstanding, repayment terms |
| security | security | cust_id, account_no, type, description |

Also ask: how often it is refreshed, and the as-of date (the report needs quarter-end figures).

## Build order
1. Per-quarter copy of Part I; `cust_id`; security type. Verify: editing Q3 leaves approved Q2 unchanged.
2. New borrower / report by Customer ID (maker cannot create one today).
3. New entry screens, with the change history. Verify: every edit logs old and new value; locked reports refuse edits.
4. Part VI dropdowns. 5. RBI-format report, PDF, Excel. 6. Role rule by scale.
7. Finacle adapter against the DIT tables (blocked until they exist; mock until then).

Steps 1-6 need nothing from other teams.
