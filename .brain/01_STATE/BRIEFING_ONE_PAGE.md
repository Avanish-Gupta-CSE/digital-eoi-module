# ONE-PAGE BRIEFING — Digital EoI Module (read this first when someone asks)

Updated 2026-12-24. Everything below is traceable to the FCC letters, the RBI circular, or `.brain/`.

## 1. What we have to do
FCC (Flagship Corporate Credit Department) asked DIT, in three letters (HO/FCC/571/2026-27 of 21.08.2026,
HO/FCC/889/2026-27 of 19.11.2026, and a follow-up of 23.12.2026), to build a **Digital EoI Module**.
- **Why:** RBI's Transfer and Distribution of Credit Risk Directions (28.11.2025), paras 127 and 128, require banks lending
  to a borrower together (consortium / multiple banking) to **exchange credit information every quarter** in the RBI format, **Annex II**.
- **What FCC asked for (4 points):**
  1. Auto-fetch borrower and facility-wise data from Finacle.
  2. Capture sanctioned limits, outstanding, defaults, account conduct and related credit information.
  3. Generate Annex II automatically, with a **maker-checker** workflow.
  4. A dashboard (and alerts) for quarterly generation, submission and maintenance, with an audit trail.
- **Agreed scope (owner decision):** Annex II only; dashboard shows status only, **no alerts** until someone asks.

## 2. What gaps are there (and at which level)
**The gap is at the requirement level, not the technology level.** The letters are short and enclose only the RBI format. They do not say:
| Gap | Who can close it |
|---|---|
| Which Annex II fields come automatically from Finacle and which the maker fills | FCC |
| On what basis data is fetched (CIF, account number, a list) and which borrowers appear | FCC |
| Part VI rating rules: final or suggestion, and over what period | FCC / Risk |
| Where the derivatives and un-hedged foreign currency data (Parts IV, V) come from | FCC / Treasury |
| Recipients, sending method and file format; due dates; correction after approval | FCC (held back for now) |
| Access to the Finacle database, the real tables and columns, SSO, UAT server | DIT (Finacle / DBA / infra) |

## 3. What questions we have
- **Sent to FCC (mail of 2026-12-23 + Excel):** the field-by-field split for all of Annex II; the fetch basis and borrower population;
  Part VI rules; the Parts IV and V source. Text: `MAIL_TO_FCC_2026-12-23.md`; sheet: `Annex_II_Field_Classification.xlsx`.
- **Held back for later:** output and recipients, calendar and dashboard contents, correction and retention (`QUESTIONS_FOR_FCC.md`).
- **For DIT (separate):** how to reach the Finacle DB, the real schema, SSO and roles, UAT and deployment.
- Full list with priorities: `OPEN_POINTS.md`.

## 4. What we know at the moment
- **The format is fixed by RBI** (Annex II, Parts I-VI) and checked against the circular. Part VI has an RBI grading table (Good / Satisfactory / Below Par).
- **Finacle data will be read straight from the Finacle database** (no API, no Integrator). The key and the real tables are not known yet.
- **Roles:** Scale 3 and below are makers; Scale 4 and above are checkers (owner decision).
- **What exists today:** a working application on sample data. Annex II Parts I-VI screens with maker entry, Part VI suggested grading,
  maker-checker with audit log and re-open, dashboard with status filters, print and CSV export. Security hardening and UCO look and feel are done.
  Automated tests and guardrail checks **pass in CI** (PR #36). It uses **no real bank data**.
- **What does not exist yet:** the live Finacle connection, real bank login, and anything that depends on the open points above.

## If asked "why is it delayed?" (a factual answer, not a defence)
"The letters give the RBI format but not how each field is to be filled or which borrowers are in scope, so the requirement is not yet frozen.
We have sent FCC the field-by-field sheet and asked for a meeting to freeze it. A working prototype on sample data is ready, so once FCC answers,
the Finacle connection is the main work left, and that also needs DIT's access to the Finacle database."
