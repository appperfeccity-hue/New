# Independent Audit Report — <feature/change name>

> Stage 6 artifact. Produced by a reviewer who is NOT the change's author.

- **Change / spec ID:** · **Author of change:** · **Auditor:** · **Date:**

## 0. Independence declaration (mandatory, first)
State plainly one of:
- **Independent** — the auditor did not author/implement this change and derived findings from primary sources.
- **Author-executed self-review** — the auditor is the author / shares the author's context; this is NOT independent; the change must be held for a separately appointed reviewer.
- **Author-controlled** — spawned/steered by the author; NOT independent.

If not independent, do not issue a PASS; record CANNOT-CERTIFY-INDEPENDENCE and stop.

## 1. Scope & sources examined
Spec, contracts/decisions (paths+revisions), code (paths), migrations, test evidence, logs. How each was independently derived/recomputed.

## 2. Findings
Ranked, most severe first.

| # | Severity | Area | Finding | Primary source (path:line) | Failure scenario |
|---|---|---|---|---|---|

Areas to cover: spec-vs-implementation; authority ownership; unauthorized dependencies; permission enforcement (placement immutability, authz, lifecycle gates); data integrity (reject-not-backfill, identifiers); security; test evidence (re-run/recompute); regression risk.

## 3. Evidence integrity
Hashes recomputed for any manifest/frozen package (values compared, not labels). State whether the author's reported results reproduced.

## 4. Verdict
PASS | PASS-WITH-FINDINGS | FAIL | CANNOT-CERTIFY-INDEPENDENCE.

## 5. Governance note
Independent verification is **not** owner approval. Owner approval is **not** publication to the default branch. List the remaining governance steps.
