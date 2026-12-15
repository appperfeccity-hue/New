# Evidence Management

Governance is only as good as its evidence. This reference defines how to keep states, traceability, and evidence honest.

## Keep the states distinct

`Proposed` · `Approved` · `Implemented` · `Independently verified` · `Accepted/Released` · `Rejected` · `Open`.

- Approved ≠ Implemented. Implemented ≠ Independently verified. Independently verified ≠ Owner-accepted. Owner-accepted ≠ Published to default branch.
- **Provisional is never ratified.** Label provisional work as provisional everywhere it appears; never present it as final/approved.
- Never claim completion without evidence; never claim a verification you did not perform; never claim independence you do not have (`independent-audit.md`).

## Traceability chain

Maintain the chain for every material change:

```
Requirement → Contract/Decision → Specification → Implementation → Test → Audit → Approval
```

Each link cites the previous by concrete identifier/path. A spec cites the governing contract; an implementation cites its spec; a test cites the invariant it guards; an audit cites the evidence it examined.

## Handling conflicting documents

When two documents conflict:

1. Identify both documents (exact path + revision).
2. Establish each one's revision and approval status.
3. Determine which is authoritative (newer approved revision, or the one the governance owner designates).
4. **Record the conflict** explicitly (do not silently pick one).
5. **Do not silently rewrite historical evidence.** Supersede with a new revision that references what it replaces; keep the prior revision intact.

## Frozen evidence

- Some packages are **frozen** (e.g. an evidence set handed to an independent reviewer). Do not modify, regenerate, or "clean up" a frozen package. Reproduce it verbatim; re-reference it; never overwrite it.
- Integrity is proven by recomputing hashes, not by trusting a prior "it passed" note. A reported manifest check is the *author's reported result*; genuine integrity verification is an independent recomputation by a non-author.

## Integrity-logging convention for this skill's own work products

When producing a governance package (specs, reports, audits), record:
- a **baseline** log (repo branch/commit/working-tree fingerprint before work);
- an **end** log (same, after);
- a `SHA256SUMS` manifest of the deliverables, created **last**;
and compare hash **values** (not just labels) when checking integrity. This is the same discipline the WallCraft governance workstream uses.
