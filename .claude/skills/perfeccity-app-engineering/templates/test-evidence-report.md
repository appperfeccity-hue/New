# Test Evidence Report — <feature/change name>

> Stage 5 artifact. Evidence = real, reproducible output. No fabricated or predicted results.

- **Spec ID:** · **Author:** · **Date:**
- **Environment:** branch/commit, disposable copy? (Y/N), DB (Testcontainers Postgres version), toolchain versions.

## 1. Commands run (verbatim)
```
# e.g.
mvn -f backend/pom.xml verify
npm run -w @wallcraft/frontend test
```

## 2. Acceptance-criteria → test mapping
| Acceptance criterion | Test (class/name or file) | Positive / Negative | Result |
|---|---|---|---|

## 3. Invariant coverage
For each applicable invariant, the test(s) proving it holds, including the **negative control** showing the test fails against a broken implementation.

| Invariant | Positive test | Negative test | Negative-control verified? |
|---|---|---|---|
| Placement immutability |  |  |  |
| Product role independence (reject-not-backfill) |  |  |  |
| Two BOM / shared structural invariants |  |  |  |
| Actual BOM lifecycle; TPS requires protected |  |  |  |
| TPS title retains "NOT A COMMERCIAL QUOTATION"; ops distinct |  |  |  |
| Authz allow + deny |  |  |  |
| Module boundaries (Modulith verify) |  |  |  |

## 4. Raw output
Paste the actual pass/fail output (or attach/reference the log file). Include counts.

## 5. Failures & resolution
Any failing test, the output, and how it was resolved (or why it is waived — with authorization).

## 6. Honesty statement
These results were produced by running the commands above. This is **author verification**; independent audit (Stage 6) is still required.
