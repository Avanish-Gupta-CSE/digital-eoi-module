# QUESTIONS FOR FCC (point of contact) — Digital EoI Module

Prepared 2026-12-07. Scope is **Annex II only**, because that is all the two FCC letters enclose
(HO/FCC/571/2026-27 of 21.08.2026 and HO/FCC/889/2026-27 of 19.11.2026). The dashboard shows status only.
**No alerts, no e-mail, no scheduler** until someone asks for them (owner, 2026-12-07; Decision 023).
Annex I, Annex III, para 146 takeover requests and borrower-consent checks are **not asked and not assumed**:
out of scope until the bank says otherwise.

The full numbered list is the mail the owner sends (section 3). Numbers here are **not** the same as the
numbers in `OPEN_POINTS.md`; section 4 maps them.

**Update 2026-12-23:** the mail actually sent is `MAIL_TO_FCC_2026-12-23.md` with the Excel
`Annex_II_Field_Classification.xlsx`. It asks the field-by-field auto / maker split (new), and M1 (with the population question
merged in), M7 and M8. **Held back by the owner for now:** M4 (output), M5 (calendar, dashboard content), M6 (correction,
retention). **Decided, so not asked:** M3 roles (Decision 024). The mail states no Finacle source of ours.

---

## 1. The major questions: answer these and development can start on the real parts

| # | Ask | Why development waits for it | Who |
|---|---|---|---|
| M1 | **On what basis is a borrower's data fetched from Finacle** (CIF, account number, group CIF, or a list kept by FCC)? How is a consortium / multiple-banking borrower identified? | Fixes the Finacle query and the key column `eoi_borrower` does not have yet. | FCC (business), DIT (which field) |
| M2 | **Which borrowers appear?** All multiple-banking / consortium borrowers, or only above a limit? If a limit, what, and on the total limit across all facilities? | Decides the dashboard population and the query filter. | FCC |
| M3 | **Who is maker and who is checker?** Which designation or scale? Does an officer see only own branch / zone, or all borrowers? | Today every officer sees every borrower and the role rule is copied from another project. A control gap in a maker-checker system. | FCC |
| M4 | **Where does the approved report go?** Recipients, means (e-mail, portal, letter), file format (PDF, Excel), covering letter or signature? Generate only, or also send and also receive? | Decides what the "send-ready" output must be. | FCC |
| M5 | **Calendar:** fixed quarter-end as-on dates or per borrower? Days after quarter-end the report is due; from which day it shows Overdue on the dashboard? | The dashboard Due / Overdue chips hang on this. | FCC |
| M6 | **Correction after approval:** re-open, new version, or amendment note? Who approves? Keep earlier versions? Retention period for reports and audit rows? | Decides version storage and the audit table. | FCC |
| M7 | **Part VI grade:** advisory (maker may change) or final? Counted over which period (quarter, 12 months, since sanction)? Where is the derivatives conduct rated on the form? | The rating changes completely with the period. | FCC, Risk |
| M8 | **Derivatives (Part IV) and un-hedged foreign currency (Part V):** does Treasury hold the figures in a system, or does the maker key them? Is Part V filled for every borrower or only where UCO Bank leads (para 129)? | These are the least likely to be in Finacle. | FCC, Treasury |

### Also needed, but from DIT and not FCC (separate mail)
| # | Ask | Why |
|---|---|---|
| D1 | How do we reach the Finacle DB: replica / ODS or the live schema, which DB user, DB link or JDBC, network route, and a test schema with masked data? | Owner confirmed it is a direct DB read (no API, no Integrator). Access details remain. |
| D2 | The real Finacle tables and columns for each Annex II field. Which fields are **not** in Finacle (over-drawing counts, adjustment periods, LC/BG devolvement, stock-statement delay, charge-creation delay, security, directors, group CIF)? | Our table names are guesses from general Finacle knowledge. |
| D3 | The real SSO token and key handling, the HRMS lookup, and the maker / checker role rule. | Role mistakes are a control failure. The dev login and test code must go before audit. |

### What we can do now without any answer
Keep the Annex II screens, maker-checker, audit and scoring as they are; keep Finacle behind `FinacleDataSource`
with the mock. We start **no** live Finacle code until M1 and D1/D2 are answered.

### Order to ask in
M1 → M2 → M3 → M4 → M5 → M6, then M7 and M8. D1 and D2 go to DIT on the same day as M1.

---

## 2. Each major question carries what the app does today (so nobody reads a guess as a fact)
| # | What the app does today | Source of that behaviour |
|---|---|---|
| M1 | `eoi_borrower` has no Finacle key; `syncReport(reportId)` takes only our own id; mock data only. | `db/schema.sql`, `FinacleDataSource` |
| M2 | No filter; the seeded borrowers appear. Property `eoi.borrower-threshold-amount` exists. | `application.properties` |
| M3 | Scale IV–VII or SOL 7115 / 7103 decides checker (copied from `UcoRealtyStaff`); no row-level restriction. | `AuthController` |
| M4 | Print stylesheet and CSV export only; no sending, no inbound storage. | `ReportEditController` |
| M5 | Property `eoi.current-quarter`; Due / Overdue chips exist on the dashboard. | `DashboardController` |
| M6 | Checker-only re-open of an approved report with a 10–500 character reason; preparer barred; audit row `REOPEN`. | `WorkflowController` |
| M7 | Advisory score; NPA forces Below Par; the upper value of an overlapping range goes to the better grade. | `ConductScoringService` |
| M8 | The maker keys both parts; Part V arithmetic follows the annex literally; no across-currency total. | Decision 018 |

---

## 3. The mail to FCC (Annex II only, dashboard only)

**Subject: Digital EoI Module (Ref. HO/FCC/571/2026-27 dated 21.08.2026 and HO/FCC/889/2026-27 dated 19.11.2026): clarifications needed on Annex II**

**A. Priority questions**
1. Basis for fetching data from Finacle (CIF, account number, group CIF, or a list kept by FCC); how a consortium / multiple-banking borrower is identified.
2. Which borrowers appear (all, or above a limit; if a limit, what, counted on the total sanctioned limit across facilities and branches).
3. Recipients, means of sending, file format, covering letter or signature; generate only, or also send; receive and store other lenders' reports or not.
4. Calendar: fixed as-on dates or per borrower; days after quarter-end the report is due; from which day the dashboard shows it overdue.
5. Roles: who is maker and who is checker (designation or scale); whether an officer sees only own branch / zone or all borrowers.
6. Correction after approval or sending (re-open, new version, amendment note); who approves; whether earlier versions are kept; retention of reports and audit records.
7. Dashboard: which figures and views (for example pending, submitted, approved, overdue, by branch or zone); who sees it.

**B. Part VI rating rules**
8. Grade advisory (maker may change) or final (NPA is Below Par).
9. Period for counting over-drawings and defaults (quarter, 12 months, since sanction).
10. Which grade applies at an overlapping boundary value ("up to 10%" / "10 to 20%"; "within 2 months" / "beyond 2 months").
11. Where the derivatives conduct is rated on the form (the form and the guidelines table number Part VI differently).
12. Rule for the Overall Assessment (item VI): worst grade, or maker's judgement.
13. Clean RBI wording for "Track Record" and the last rows of "Quality of Management" (our scan is cut off).
14. Confirm that inventory, receivables, resource allocation, control over information, integrity, expertise and track record are maker judgement, with no system calculation.

**C. Content of the report**
15. IRAC classification (Part II): worst across facilities, or per facility.
16. Internal rating (Part II): which system, or typed by the maker.
17. Net worth of directors; changes in shareholding or management (Part I): source, and evidence attached or not.
18. Associate concerns banking with us (Part I): from the Finacle group, or maker's judgement.
19. Court cases, statutory dues, audit observations (Part III): free text by the maker acceptable, or a system of record.
20. Derivatives (Part IV) and un-hedged foreign currency (Part V): held by Treasury in a system, or keyed by the maker; Part V for every borrower or only where UCO Bank leads (para 129).
21. Rounding: ₹ crore with two decimals in Parts III–V.

**D. Planning**
22. Approximate number of borrowers and users, go-live date, who signs off user acceptance testing.

---

## 4. Mapping to `OPEN_POINTS.md`
| Mail | OPEN_POINTS | Mail | OPEN_POINTS |
|---|---|---|---|
| 1 | 23a | 12 | 14 |
| 2 | 2 | 13 | 15 |
| 3 | 3 | 14 | 16 |
| 4 | 4 | 15 | 17 |
| 5 | 6 | 16 | 18 |
| 6 | 8 (and 7) | 17 | 19 |
| 7 | new (dashboard content) | 18 | 20 |
| 8 | 10 | 19 | 21 |
| 9 | 11 | 20 | 25 |
| 10 | 12 | 21 | 22 |
| 11 | 13 | 22 | 28 |

Not in the mail, by owner's decision (Annex II only): OPEN_POINTS 1 (scope), 5 (para 146), 9 (consent).
DIT items (23, 24, 26, 27, 29) go in the separate DIT mail.
