# FIELD SOURCE MAP — Annex II, confirmed with the FCC point of contact

Started 2026-12-24. The owner reports the answers field by field. **Only rows with a code are confirmed**; blank means not yet recorded.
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
| 15 | I. Type of credit facilities (working capital loan, term loan, LC, BG, DPG etc.) | | |
| 16 | II. Purpose of loan | | |
| 17 | III. Date of loan facilities (including temporary facilities) | | |
| 18 | IV. Amount sanctioned (facility-wise) | | |
| 19 | V. Balance outstanding (facility-wise) | | |
| 20 | VI. Repayment terms | | |
| 21 | VII. Security offered: primary | | |
| 22 | VII. Security offered: collateral | | |
| 23 | VII. Security offered: personal / corporate guarantees | | |
| 24 | VII. Security offered: extent of control over cash flow | | |
| 25 | VIII. Defaults in term commitments / lease rentals / others | | |
| 26 | IX. Any other special information (court cases, statutory dues, major defaults, adverse audit observations) | | |

## Part IV: Exposure details, derivatives transactions (Rs. in crore)

| # | Field | Source | Note |
|---|---|---|---|
| 27 | Nature of derivatives transactions (plain vanilla; complex) and notional amount of contracts | | |
| 28 | Weighted average maturity of contracts | | |
| 29 | Amount of positive MTM for the bank (not due for settlement) | | |
| 30 | Amount of contracts classified as NPA | | |
| 31 | Notional amount of outstanding contracts which have been restructured | | |
| 32 | Major reasons for restructuring (in brief) | | |

## Part V: Un-hedged foreign currency exposures, currency-wise (Rs. in crore)

| # | Field | Source | Note |
|---|---|---|---|
| 33 | I. Short term exposures (less than one year): long positions, short positions, net | | |
| 34 | II. Long term exposures (one year and beyond): long positions, short positions, net | | |
| 35 | III. Overall net position (I - II) for each currency | | |
| 36 | IV. Overall net position across all currencies | | |

## Part VI: Experience with the borrower (good / satisfactory / below par)

| # | Field | Source | Note |
|---|---|---|---|
| 37 | I. Conduct of funded facilities (cash management / tendency to overdraw) | | |
| 38 | II. Conduct of contingent facilities (payment history) | | |
| 39 | III. Compliance with financial covenants | | |
| 40 | IV. Company's internal systems and procedures | | |
| 41 | V. Quality of management | | |
| 42 | VI. Overall assessment | | |
