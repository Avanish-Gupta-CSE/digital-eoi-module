# How to change the application

| Task | What to edit |
|---|---|
| A new field | one line in `report/Form.java`, one column in `db/schema.sql`, one row in `report/Annex2.java` if printed. Screens, validation, history and carry-forward follow. |
| A new repeating list | a `Section` in `Form.java`, a table (with `report_id`) in `schema.sql`, rows in `Annex2.java` |
| A field that comes from Finacle | mark it `F` or `FM`, add it to the section's `finSql` and to `eoi_finacle_data` in `schema-finacle.sql` |
| A new workflow step | a value of `ReportService.Action` and its button in `report.jsp` |

Then: `sh scripts/check-guardrails.sh` and `mvn test` (Java 25).
