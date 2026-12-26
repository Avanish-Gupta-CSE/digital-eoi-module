# OPEN POINTS — Digital EoI Module (to confirm with the bank before we go further)

Prepared 2026-12-01 after re-reading `01_Business_Requirement/BRD.pdf` (9 pages) and
`01_Business_Requirement/RBI_Circular.pdf` (57 pages; read in full: paras 121, 127-129, 146, Annex I, II, III).

Priority: **B** = blocks design or build, answer needed first. **I** = important, can start with the stated
assumption. **A** = we assume the stated default unless told otherwise.

## 0. Owner status (2026-12-01)
- **Q23a (lookup key) is the first question to be asked.** The Chief Manager will consult the FCC department.
- Owner's working understanding: data comes from Finacle's **database**; the Maker fills the rest (see Decision 022).
- **Scope fixed by the owner (2026-12-07, Decision 023):** Annex II only; dashboard only, **no alerts**. Items 1 (Annex I/III), 5 (para 146) and 9 (consent) are not asked; the "who is alerted" part of item 4 is dropped. The mail to FCC and the short list of major questions are in `QUESTIONS_FOR_FCC.md`.
- **Roles decided by the owner (2026-12-23, Decision 024):** Scale 3 and below = maker, Scale 4 and above = checker. Item 6 is closed on roles; reach (own branch / zone / all) is still open.
- **Mail sent to FCC (2026-12-23):** `MAIL_TO_FCC_2026-12-23.md` + the Excel `Annex_II_Field_Classification.xlsx`. It asks the field-wise split and items 2/23a, 10, 11, 14, 25. Items 3, 4, 8 are held back by the owner.
- Owner's gut feeling: building the application is the easy part; the wait is the answers from the team.
- **Owner has clarified (2026-12-01): Finacle data is fetched straight from the Finacle DB. There is no API and no Integrator.** Q23 is narrowed to access details (replica vs live schema, DB user, connection, masked test data). Our table names in `Finacle_Data_Gap_Analysis.md` therefore become the real work item (Q24).

---

## 1. What the two documents actually say

### The BRD (it is two short letters plus the RBI format, not a specification)
| Document | Says |
|---|---|
| HO/FCC/571/2026-27, 21.08.2026, GM Flagship Corporate Credit Department to GM DIT | Develop a "Digital EoI Module" for automated generation of credit information exchange under consortium / multiple banking arrangements, because RBI's Transfer and Distribution of Credit Risk Directions dated 28.11.2025 (para 127 and 128) require periodic exchange of credit information among lenders. |
| Four functions asked for | (1) auto-fetch borrower and facility-wise data from Finacle; (2) automated capture of sanctioned limits, outstanding, defaults, account conduct and other credit information; (3) auto-generation of the prescribed EoI format with **maker-checker workflow**; (4) **dashboard / alerts** for quarterly generation, submission and maintenance, for audit trail. |
| HO/FCC/889/2026-27, 19.11.2026 | A follow-up: asks DIT for the status and to start development in consultation with the department. |
| Enclosure | **Annex II only**: Part I bio-data, II credit quality indicators, III exposure other than derivatives, IV derivatives, V un-hedged foreign currency exposure, VI experience with the borrower, plus the "Broad guidelines" grading table for Part VI. |

What the BRD does **not** say: who the users are, how many borrowers, which lenders receive the report, how it leaves
the bank, due dates, retention, go-live date, hosting, or who approves what.

### The RBI circular (what the law requires)
| Para | Requirement | Relevance |
|---|---|---|
| 127 | Banks may evolve a mechanism for sole / multiple / consortium / syndication approach. | Enabling only; no data duty. |
| 128(1) | On fresh facilities take a borrower declaration of facilities with other lenders (**Annex I**). Existing borrowers with sanctioned limits of **₹5 crore and above**, or wherever the bank knows the borrower has other lenders: obtain the declaration and "introduce a system of exchange of information". | Defines who is in scope. |
| 128(2) | Exchange information on the conduct of the account with the other lenders (participating REs under consortium / multiple banking) in the **Annex II** format **at least quarterly**. | The core of this module. |
| 128(3) | Obtain regular certification by a CS / Cost Accountant / CA on statutory compliance in **Annex III** (the text of Annex III says "half year ended"). | Not in the BRD. |
| 128(4) | Make greater use of Credit Information Company reports. | Out of scope. |
| 128(5) | Add clauses in loan agreements (at next renewal for existing facilities) about exchange of credit information, to address confidentiality. | Legal / consent precondition. |
| 129 | The consortium leader or the bank with the largest exposure leads monitoring of un-hedged foreign exchange exposure. | Affects who must fill Part V. |
| **146** | Before taking over an account at the borrower's request, the transferee bank takes credit information from the transferor bank in **Annex II**; the transferor bank shares it "at the earliest" on request. | A **second trigger** for Annex II (on request, not quarterly). The BRD never mentions it. |

### Our understanding of what we have to build
1. Pull the account data of each in-scope borrower from Finacle and fill the machine-fillable parts of Annex II.
2. Let the maker complete what Finacle cannot supply (directors, net worth, shareholding, ratings, litigation, Part VI judgements).
3. Grade Part VI Good / Satisfactory / Below Par from the RBI table (any NPA = Below Par).
4. Maker submits, a **different** officer checks (approve or return with a reason), everything audited.
5. Produce the approved report in the RBI layout for sending to the other lenders.
6. Dashboard and alerts so each quarter's reports are created, submitted and approved on time.

Status: 1 (mock only), 2, 3, 4, 5 (screen, print, CSV) are built; the **live Finacle link, the scheduler and alerts, and sending to other lenders are not**, all waiting on the answers below.

---

## 2. Questions for the Flagship Corporate Credit Department (business owner)

| # | P | Question | Why it matters | If no answer, we assume |
|---|---|---|---|---|
| 1 | B | **Scope of v1:** Annex II only (what the letters enclose), or also Annex I (borrower declaration) and Annex III (professional diligence certificate, half-yearly), both required by para 128? | Annex I and III are separate documents with different owners and cycles. | Annex II only. |
| 2 | B | **Which borrowers appear?** Para 128(1) says limits of ₹5 crore and above **or** where the bank knows of other lenders. Is the test the **aggregate** sanctioned limit per borrower (all facilities, all branches)? Is a borrower with a single lender excluded? Is there a Finacle flag or a master list for "multiple banking / consortium"? | Decides the dashboard population and the Finacle query. | Aggregate sanctioned limit ≥ ₹5 crore, configurable, plus manually added borrowers. |
| 3 | B | **Who receives the report and how does it leave the bank?** Email with attachment, a lender portal, an API, a courier? PDF, Excel or CSV? Is a digital signature or a covering letter needed? Do we only **send**, or must we also **receive and store** other lenders' reports? | Nothing in the BRD defines a recipient. "Exchange" implies two directions. | Send-ready PDF and CSV only; no transmission and no inbound storage. |
| 4 | B | **Calendar:** fixed as-on dates (30 Jun, 30 Sep, 31 Dec, 31 Mar) or rolling "at least quarterly" per borrower? How many days after quarter end is the due date? When is a report "overdue", and who is alerted (maker, checker, zonal office, HO)? | The dashboard, the scheduler and the alerts all hang on this. | Quarter-end as-on dates, due 30 days later, set by a property. |
| 5 | I | **Para 146 takeover requests:** should the module also produce an Annex II on demand for a takeover, outside the quarterly cycle? | A different trigger and likely a different recipient. | Out of scope for v1. |
| 6 | B | **Roles and reach:** who is a maker and who is a checker (branch, zonal office, Head Office FCC)? Does a user see only own SOL / zone, or all borrowers? Which designation or scale decides checker? | We currently allow every signed-in officer to see every borrower; the role rule is a guess copied from the realty project (scale IV-VII or SOL 7115 / 7103). | No row-level restriction; scale rule as copied. **Needs the bank's rule.** |
| 7 | I | **Same-officer rule:** the officer who prepared the report cannot approve it. May that officer also **re-open** an approved report? Who may re-open, and with what approval? | Built today with the preparer barred, as for approve. | Preparer barred. |
| 8 | B | **After approval and sending:** how is a mistake corrected? A new version, an amendment note, or a re-opened report? Must the earlier sent version be kept? How long must reports and audit rows be retained? | Decides whether we store versions and what the audit table must hold. | Re-open to the maker; audit rows kept, no deletion. |
| 9 | I | **Confidentiality / consent:** is the borrower's consent for sharing information (para 128(5), Annex III item IX) already in the loan agreements for all in-scope borrowers? Should the module record consent per borrower and block the report if it is missing? | Sharing without it is a legal risk for the bank. | No consent check. |

### Part VI grading rules (the RBI "Broad guidelines" table) — Credit Department and Risk
| # | P | Question | Why it matters |
|---|---|---|---|
| 10 | B | Is the computed grade **advisory** (the maker may change it, except NPA which forces Below Par) or **binding**? | We built it advisory. |
| 11 | B | **Period** for counting over-drawings and defaults: the quarter, the last 12 months, or since sanction? The table does not say. | The rating changes completely. |
| 12 | I | **Boundaries:** the table overlaps at the edges (over-drawing extent "Upto 10%" and "10 to 20%"; "Within 2 months" vs "Beyond 2 months"). Confirm that the upper value belongs to the **better** grade. | We assume the better grade at an edge. |
| 13 | B | **Numbering mismatch in the RBI form:** the form's Part VI has I funded, II contingent, III covenants, IV internal systems, V quality of management, VI overall. The guidelines table has an extra **derivatives** group, so its numbering shifts by one. Where is the derivatives conduct rated on the form: inside item II, or in its own line? | Without this we cannot place the derivatives grade. |
| 14 | I | **Overall Assessment** (item VI) has no rule in the table. Worst of the five? Judgement by the maker? | |
| 15 | I | The scan of the rubric is cut off for **"Tract Record"** (Satisfactory and Below Par wording) and the last rows of Quality of Management. We need the clean RBI wording. | The scan is unreadable in places. |
| 16 | I | Items **inventory, receivables, resource allocation, control over information, integrity, expertise, track record** are judgements. Confirm they are maker-entered with no system computation. | |

### Part-wise content questions
| # | P | Question |
|---|---|---|
| 17 | I | Part II-I **IRAC classification:** is it the borrower's worst classification across all facilities, or per facility? |
| 18 | I | Part II-II **internal rating with narration:** which rating system holds it, or is it typed by the maker? |
| 19 | I | Part I-VI **net worth of directors** and I-IX **changes in shareholding or management:** the source (CA certificate, annual report, KYC)? Must evidence be attached? |
| 20 | I | Part I-VIII **associate concerns banking with UCO Bank:** by Finacle group CIF, or maker judgement? |
| 21 | I | Part III-IX court cases, statutory dues, audit observations: free text by the maker. Confirm that is acceptable and no system of record exists. |
| 22 | A | Amounts in **₹ crore** (Parts III-V): rounding rule from Finacle rupees (we show two decimals). |

---

## 3. Questions for DIT / Finacle / Treasury / Information Security

| # | P | Question | Why it matters | If no answer, we assume |
|---|---|---|---|---|
| 23 | B | **How do we read Finacle:** *Owner states: directly from the Finacle database; no API and no Finacle Integrator.* Still to confirm: read-only replica / ODS or the live CBS schema? Which DB user and who grants it, a DB link or a direct JDBC connection, network route from the module's server, and is there a test schema with masked data? | The one answer that fixes the architecture. | Interface kept behind `FinacleDataSource`, mock only. |
| 24 | B | **Where does each item live?** Our field map uses Finacle table names (CMG, GAM, LAM, SRM, LALD / LAD) from general knowledge, not from the bank's schema. Please confirm the real tables and columns, and which items are **not** in Finacle: overdrawing counts, adjustment periods, LC/BG devolvement, stock-statement delay, charge-creation delay, security details, directors, group CIF. | We cannot promise auto-fill for Part VI and parts of III. | Those items are entered by the maker. |
| 23a | B | **Lookup key:** on which basis is data fetched from Finacle for a borrower: **CIF / customer ID**, **account number** (then rolled up to the borrower), group CIF, or a bank-maintained list of consortium borrowers? Which Finacle field identifies the consortium or multiple-banking arrangement? | Fixes the Finacle query and the borrower population (Q2). Today `eoi_borrower` has **no Finacle key column**, and `FinacleDataSource.syncReport(reportId)` takes only our own report id, so a key column (and the join rule) must be added once this is answered. | CIF as the key; accounts rolled up by CIF. **Owner is taking this to the Chief Manager, who will consult the FCC department.** |
| 25 | B | **Derivatives (Part IV) and un-hedged foreign currency exposure (Part V):** does Treasury hold notional, weighted-average maturity, positive MTM, NPA flag, restructured notional, and MTM overdue ageing? Is UFCE position captured anywhere? Para 129 puts the lead role on the consortium leader or the bank with the largest exposure: does UCO Bank fill Part V in every case? | These are the least likely to be in Finacle. | Maker keys them from Treasury reports. |
| 26 | B | **Login:** confirm the real SSO token and key handling (`/entry?Value=`, AES-GCM), the HRMS lookup, and the role rule for maker and checker. The development login and the test code `123456` must be switched off before audit. | Role mistakes are a control failure in a maker-checker system. | Current copy of the realty pattern. |
| 27 | I | **Environment and rules:** Oracle 19c UAT schema and who runs the scripts; Tomcat / WAR deployment; the bank's secure-coding sign-off and VAPT schedule; log folder policy; password and secrets storage. | | Oracle 19c, WAR, no secrets in code. |
| 28 | I | **Non-functional:** number of borrowers and concurrent users, availability expectation, go-live date, UAT sign-off owner. | The letters give none. | Small volume, single node. |
| 29 | A | **Date handling and calendar** (holidays, quarter close, Finacle end-of-day timing) for the as-on date of the extract. | | Extract as of the previous working day. |

---

## 4. Things we found in the documents themselves (for you to know before the meeting)
- The BRD is **two letters and one annexure**. The letters cite "para 127 and 128" but Annex II is also used by **para 146**; Annex I and III are in the circular, not enclosed with the letters.
- Annex III is **half-yearly** and signed by an outside professional; it cannot be generated from Finacle at all. It is a document-tracking task if the bank wants it.
- The RBI form's Part VI and its grading table are **numbered differently** (question 13).
- The circular's Part I item **VI "Net worth of Directors / Partners"** and **IX "Changes in shareholding"** have no system source anywhere.
- `RBI/DOR/2025-26/159` (the circular) comes into force on its web-posting date; only Part B (co-lending) has the 1 January 2026 date, so **no extra start date applies to Chapter I (para 128)**. Please confirm with Compliance if the bank applies a later internal date.

## 5. What we propose to do once these are answered
1. Wait for answers **1, 2, 3, 4, 6, 8, 10, 11, 13, 23, 23a** (the blockers).
2. Meanwhile keep the Annex II build as it is; no live Finacle code until **23** and **24** are known.
3. Build in this order after the answers: roles and reach (6) → live Finacle adapter (23-25) → scheduler and alerts (4) → send-ready output or transmission (3) → audit of edits and clean-up of dev login (26).
