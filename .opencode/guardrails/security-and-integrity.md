# Guardrail 3 — Security and integrity (binding, machine-checked)

Binding for every agent. The first build of this app broke every rule below (stored XSS, no CSRF,
no CSP, any maker could approve, approved reports editable, rows deletable through another
report's URL). A reviewer found them; this file is so nobody has to. Rules 1-4 and 9 are also
checked by `sh scripts/check-guardrails.sh`; rules 3-5 by `GuardrailsTest`. A red gate is a red PR.

**Copy the pattern, do not invent one.** Each rule names a real file. Open it, copy its shape.
More examples: `.opencode/patterns/`. Past mistakes: `.opencode/LESSONS.md`.

## The ten rules

| # | Rule | Copy this |
|---|---|---|
| 1 | **Escape output.** Every `${...}` that prints text in a JSP or tag file goes through `<c:out>`, also inside attributes. | `WEB-INF/tags/input.tag` |
| 2 | **CSRF.** Every posting `<form>` carries `<input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">`. GET never changes data. | `WEB-INF/tags/page.tag` |
| 3 | **Who may do it (role).** Check the role on the server, not by hiding a button. | `ReportService.require` |
| 4 | **From which status.** The UPDATE itself carries the status (and version); zero rows = refuse. Never read-then-write. | `ReportService.claim`, `ReportService.act` |
| 5 | **Whose row.** SQL on a report's row also matches `report_id`. | `Store.save` |
| 6 | **Frozen reports.** Report data is written only after `claim(reportId, version)` in the same transaction. A new write path must call it. | `ReportService.save` |
| 7 | **Audit.** Every status change and value change writes `eoi_audit` in the same transaction. | `ReportService.write` |
| 8 | **Errors.** Never show SQL or stack traces. Throw `IllegalStateException` with a plain message. | `ReportController.refused` |
| 9 | **No secrets.** No password, key, token or default credential in code or properties. | `application.properties` |
| 10 | **Exports.** Excel cells are written as text, never as formulas. | `Xlsx.row` |

SQL values are always bound `?` parameters. Table and column names are concatenated in `Store` only, and
come from `Form`.

## The negative tests (required for every new POST)

In the style of `ApplicationTest.refusals`: **wrong role**, **wrong status or stale version**,
**another report's row id**, and escaping of typed text. CSRF is covered by `SecurityFiltersTest`.

## Before you start any new area

Read `.brain/03_SYSTEM/Architecture.md`, then the matching reference in the bank's sister project
`/Users/avanish/Documents/Projects/uco-realty-v3/UcoRealtyStaff` (config, controllers) and its
`.brain/03_SYSTEM/Secure_Coding_Compliance.md` (the bank's secure-coding office order, point by point).
The bank's order wins over convenience.

## Scope of a change

Touch only the lines the task needs. Do not rewrite, rename or "tidy" working code next to yours (a
dry run rewrote the existing return-form JS to share a helper: that is a separate task, and a risk
to a security-relevant screen). Add alongside; if sharing code really is needed, ask the Manager.

## Report format (adds one line)

`CHANGED`, `TEST`, `RUN`, `SECURITY`, `OPEN`. `SECURITY` lists rules 1-10 as `yes` / `n/a because ...`
and the four negative tests as `done` / `n/a because ...`.

## Stop and ask

New dependency, Spring Security, weakening a header, a default password "just for dev", turning the
lock or the CSRF filter off for a URL, or any rule above that cannot be met.
