# Contracts

Machine-readable contracts live in the repository's top-level `contracts/` folder (G4 §3).

| Contract | Location | Status |
|---|---|---|
| G1 MVP Business Workflow & Developer Specification v1.0 | not in repository | **Not supplied** (Q-26). Governing functional architecture. |
| G2 Implementation Contract Specification v1.0 | not in repository | **Not supplied** (Q-26). Governing implementation contract. |
| G3 Canonical Parameter Dictionary v1.0 (frozen) | `contracts/parameter-dictionary/` | **Not supplied.** `cpd-v1.0.json` is a developer **placeholder**, not the production parameter contract. |
| G2 amendment: Primary Product Role (`PANEL` / `SUPPORTING_PRODUCT`) | `docs/contracts/g2-amendment-primary-product-role-v1.0.md` | **DRAFT, awaiting owner approval.** Implements OD-C12 in contract form. Not an approved contract; no code may change on it yet. |
| ADR AB-01: Product Role lock at publication | `docs/decisions/adr-ab-01-product-role-lock.md` | **PROPOSED**, awaiting architecture approval. Enforces approved G2-R5 / G2-R5b. Not implemented. |
| API contracts | `contracts/api-contracts/` | Empty. Blocked on the G2 signatures (Q-26). |
| Architecture contracts | `contracts/architecture-contracts/` | Empty. The module dependency contract is enforced by code (`package-info.java` + `ArchitectureTest`). |

Requirements that depend on G1, G2 or G3 stay **NOT AUDITABLE** in
`docs/compliance/compliance-audit-v1.0.md` until the authoritative documents are supplied. They must not be
replaced by engineering assumptions.
