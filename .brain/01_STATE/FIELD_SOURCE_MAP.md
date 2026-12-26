# FIELD SOURCE MAP — Annex II, confirmed with the FCC point of contact

Started 2026-12-24; **all 42 fields recorded** (F 9, FM 6, M 27). The owner reports the answers field by field. **Only rows with a code are confirmed**; blank means not yet recorded.
This file replaces the guesses in `../03_SYSTEM/Finacle_Data_Gap_Analysis.md`.

| Code | Meaning |
|---|---|
| **F** | Fetched from Finacle |
| **M** | Entered manually by the maker |
| **FM** | Fetched from Finacle if present, otherwise the maker enters it |


## Part I: Bio-data of the company

| # | Field | Source | Note |
|---|---|---|---|
| 1 | I. Borrowing party's name and address | F |  |
| 2 | II. Constitution | F |  |
| 3 | III. Names of directors / partners | FM | Multi-valued (several directors). Manual entry when Finacle has none |
| 4 | IV. Business activity: main | M |  |
| 5 | IV. Business activity: allied | M |  |
| 6 | V. Names of other financing banks | M |  |
| 7 | VI. Net worth of directors / partners | M | Multi-valued, one value per director / partner in field 3 |
| 8 | VII. Group affiliation, if any | M |  |
| 9 | VIII. Associate concerns, if banking with the same bank | M | RBI form prints it as 'Date on associate concerns' |
| 10 | IX. Changes in shareholding and management from the previous report, if any | M |  |

## Part II: Major credit quality indicators

| # | Field | Source | Note |
|---|---|---|---|
| 11 | I. IRAC classification | F |  |
| 12 | II. Internal credit rating with narration | F | Rating and its narration |
| 13 | III. External credit rating, if any | F |  |
| 14 | IV. Latest available annual report of the borrower (as on) | M |  |

## Part III: Exposure details other than derivatives (Rs. in crore)

| # | Field | Source | Note |
|---|---|---|---|
| 15 | I. Type of credit facilities (working capital loan, term loan, LC, BG, DPG etc.) | FM | Per facility. Maker edits / enters if not available in Finacle |
| 16 | II. Purpose of loan | M | Per facility |
| 17 | III. Date of loan facilities (including temporary facilities) | F | Per facility. This is the date of sanction |
| 18 | IV. Amount sanctioned (facility-wise) | F | Per facility |
| 19 | V. Balance outstanding (facility-wise) | F | Per facility |
| 20 | VI. Repayment terms | F | Per facility |
| 21 | VII. Security offered: primary | FM | 'Security offered' (21-24): owner says an entry is one of the four types (primary, collateral, guarantee, cash-flow control). **Working assumption (owner, 2026-12-24):** a facility can have more than one entry; owner will confirm with FCC |
| 22 | VII. Security offered: collateral | FM |  |
| 23 | VII. Security offered: personal / corporate guarantees | FM |  |
| 24 | VII. Security offered: extent of control over cash flow | FM |  |
| 25 | VIII. Defaults in term commitments / lease rentals / others | M |  |
| 26 | IX. Any other special information (court cases, statutory dues, major defaults, adverse audit observations) | M |  |

## Part IV: Exposure details, derivatives transactions (Rs. in crore)

| # | Field | Source | Note |
|---|---|---|---|
| 27 | Nature of derivatives transactions (plain vanilla; complex) and notional amount of contracts | M |  |
| 28 | Weighted average maturity of contracts | M |  |
| 29 | Amount of positive MTM for the bank (not due for settlement) | M |  |
| 30 | Amount of contracts classified as NPA | M |  |
| 31 | Notional amount of outstanding contracts which have been restructured | M |  |
| 32 | Major reasons for restructuring (in brief) | M |  |

## Part V: Un-hedged foreign currency exposures, currency-wise (Rs. in crore)

| # | Field | Source | Note |
|---|---|---|---|
| 33 | I. Short term exposures (less than one year): long positions, short positions, net | M |  |
| 34 | II. Long term exposures (one year and beyond): long positions, short positions, net | M |  |
| 35 | III. Overall net position (I - II) for each currency | M |  |
| 36 | IV. Overall net position across all currencies | M |  |

## Part VI: Experience with the borrower (good / satisfactory / below par)

| # | Field | Source | Note |
|---|---|---|---|
| 37 | I. Conduct of funded facilities (cash management / tendency to overdraw) | M |  |
| 38 | II. Conduct of contingent facilities (payment history) | M |  |
| 39 | III. Compliance with financial covenants | M |  |
| 40 | IV. Company's internal systems and procedures | M |  |
| 41 | V. Quality of management | M |  |
| 42 | VI. Overall assessment | M |  |

## Answers so far (owner-reported, 2026-12-24)
1. A facility can have more than one security: **yes, for now**.
2. A value fetched from Finacle can be **corrected by the maker**.
3. Part VI: the maker picks per sub-parameter from dropdowns, with Other + text box (`../03_SYSTEM/PartVI_Dropdowns.md`).
4. Finacle lookup key: **Customer ID**, for now.

## Open questions (owner keeps these open, 2026-12-24)
1. Can a facility have more than one security? (assumed **yes**)
2. Over-drawings Good but extent Below Par: does the maker choose the item's grade, or is it the worst one? (assumed: **maker chooses**)
3. If the maker picks "Other", what does the report show? The form allows only Good / Satisfactory / Below Par. (assumed: the maker's final grade)
4. Finacle table: DIT is to create it with all values to fetch. When, with which columns, and refreshed how often? (`../03_SYSTEM/design/DESIGN.md`)
5. Written confirmation of the field split.

6. Part V prints "Overall Net Position (I - II)". Built literally (short-term net less long-term net). Is it meant to be the sum?
7. By which date is a quarter's report due? (placeholder: 45 days)
8. ~~Should a branch see only its own borrowers?~~ Answered by the owner: no restriction for now.
9. Track record, "Satisfactory": the RBI scan cuts the wording off after "Executions /".

10. DIT Finacle table: what sign does `outstanding_amount` carry for a debit balance? We assume positive, and a negative value is a credit balance.
11. No "as on" date in the Finacle table, but the report prints the quarter-end date.

Accepted by the owner: the maker picks the final grade, with sub-point colours as a guide.
Built: every value change is recorded with who and when.

## The Finacle table DIT has to provide
`eoi_finacle_data`, one table, several rows per Customer ID (`src/main/resources/db/schema-finacle.sql`). Column names are our proposal.

| record_type | Columns | Annex II |
|---|---|---|
| CUSTOMER (one row) | borrower_name, address, constitution | Part I |
| CUSTOMER | irac, internal_rating, internal_narration, external_rating | Part II |
| DIRECTOR (per person) | person_name, designation | Part I directors / partners |
| FACILITY (per account) | account_no, facility_type, facility_date, sanctioned_amount, outstanding_amount (rupees), repayment_terms | Part III |
| SECURITY (per security) | account_no, security_type (PRIMARY, COLLATERAL, GUARANTEE, CASH_FLOW), description | Part III |
