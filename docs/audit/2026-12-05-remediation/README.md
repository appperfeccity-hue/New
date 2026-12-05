# Remediation Phase 1 — 2026-12-05

Follow-up to the audit in `docs/audit/2026-12-05/`. Only D-01/D-02 were authorized for implementation. Everything
else here is a baseline record, a plan, a proposal or an open decision.

| # | Report |
|---|---|
| 01 | [Remediation baseline and tracking table](01-remediation-baseline.md) |
| 02 | [Security remediation (data-level access, authentication recommendation)](02-security-remediation.md) |
| 03 | [BOM validation remediation (D-01, D-02): implemented](03-bom-validation-remediation.md) |
| 04 | [Product Role defects (D-03, D-04, D-05): not changed](04-product-role-defects.md) |
| 05 | [Database and query review (index migration for review; R-01 proposal)](05-database-and-query-review.md) |
| 06 | [Frontend quality review](06-frontend-quality-review.md) |
| 07 | [Test and verification results](07-test-and-verification-results.md) |
| 08 | [Owner decisions required](08-owner-decisions-required.md) |
| 09 | [Final remediation summary](09-final-remediation-summary.md) |

`evidence/live-probe.py` is the script used for the live probes in reports 01, 03 and 07. It is not part of the build.
