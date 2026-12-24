# PART VI — maker dropdowns (owner-reported, 2026-12-24)

Each sub-parameter is one dropdown with the three RBI bands, plus **Other** with a text box for a value that fits none.
Label and colour per choice: **Good** (green), **Satisfactory** (yellow-orange), **Below Par** (red), **Other** (grey).
Always show the word with the colour (guardrail: status as text, not colour alone). No inline styles (CSP): use CSS classes.
Options are copied from the RBI "Broad guidelines" table in the BRD scan (pages 7-9).

| Group | Sub-parameter | Good | Satisfactory | Below Par |
|---|---|---|---|---|
| Funded facilities | Over-drawings (no. of times) | Upto 4 times | 5 to 6 times | Above 6 times |
| Funded facilities | Average period of adjustment | Within 1 month | Within 2 months | Beyond 2 months |
| Funded facilities | Extent of overdrawings (% of limit) | Upto 10% | 10 to 20% | Above 20% |
| Contingent facilities | No. of defaults | Upto 2 times | 3 to 4 times | Above 4 times |
| Contingent facilities | Average period of adjustment | Within 1 week | Within 2 weeks | Beyond 2 weeks |
| Derivatives | Contracts with positive MTM overdue more than 30 days | <25% | 25-50% | >50% |
| Derivatives | Overdue more than 90 days, classified NPA, later regularised | <1% | 1-5% | >5% |
| Derivatives | Contracts restructured in the relevant period | <25% | 25-50% | >50% |
| Financial covenants | Stock statement / financial data | Timely | Delay upto 15 days | Delay over 15 days |
| Financial covenants | Creation of charge | Prompt | Delay upto 2 months | Delay over 2 months |
| Internal systems | Inventory, receivables, resource allocation, control over information (one each) | Adequate systems are in place | In place but not adhered | Adequate systems are not in place |
| Quality of management | Integrity | Reliable | Nothing adverse | Cannot be categorized in previous columns |
| Quality of management | Expertise / competence / commitments | Professional & visionary | Have necessary experience | "-do-" |
| Quality of management | Track record | Timely | "Executions /" (cut off in the scan) | "-do-" |

RBI note: a contract classified NPA and still NPA on the exchange date is shown as Below Par.

## Open
1. The form needs one grade per item (I to VI). When sub-parameters differ, does the maker pick it, or is it derived (for example the worst)?
2. What does the report print for a sub-parameter marked Other? The form allows only Good / Satisfactory / Below Par.
3. Full wording for Track record (Satisfactory); "-do-" is read as repeating Integrity's Below Par text.
4. Derivatives has no item of its own on the form: under which item is it shown?
