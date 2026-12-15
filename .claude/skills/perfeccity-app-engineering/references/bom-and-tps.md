# BOM & TPS Contracts

Authoritative: `docs/contracts/bom-placement-consistency-stage-3b-supplement.md`, `docs/decisions/stage-3b-bom-placement-rule-a-decision-record.md`, `docs/decisions/gd-3-q17-a08-product-snapshot-and-tps-regeneration-decision-record.md`, `docs/decisions/q-6-protection-time-revalidation-decision-record.md`. Module: `bomcalculation` (capability), `tps` (capability), with ownership anchored in `design` and `project`.

## Exactly two BOM authorities

1. **Reference BOM** — owned by **Design Truth**. Designer-authored.
2. **Actual BOM** — owned by **Project Truth**.

Do **not** invent additional BOM types. Do not create a third "effective"/"merged"/"cached" BOM authority. `bomcalculation` is a shared capability that *computes*; it does not *own* a BOM.

Reference BOM and Actual BOM share the **same applicable structural invariants** even though they have different owners (Eval Scenario D). Role/classification consistency (from Product Truth) applies to both; neither stores a product-role column (invariant 5).

## Actual BOM lifecycle

```
PREPARE → VALIDATE → APPROVE → PROTECT
```

- Only a **protected** Actual BOM is eligible for TPS generation.
- Protection-time **revalidation** behavior: `q-6-protection-time-revalidation-decision-record.md`.
- Product snapshot & TPS regeneration behavior: `gd-3-q17-a08-…`. Read it before changing snapshot or regeneration logic — it governs what a regenerate does to snapshots.

Never short-circuit the gate: generating TPS from an unprotected Actual BOM must be **rejected** (Eval Scenario E).

## TPS — technical planning document

- Ownership split, preserve it:
  - **Project** owns the TPS *association* and *history*.
  - **TPS module** owns the technical planning *documents*.
  - Orchestration *coordinates* operations; it is not an authority.
  - TPS must **not** become another Project authority.
- Keep these operations **distinct** — do not merge them:
  - `generateTps` — produce a TPS from a protected Actual BOM.
  - `regenerateTps` — regenerate per the snapshot/regeneration decision.
  - `associateTps` — associate a TPS with a project (history).
- **Document title must be exactly: `NOT A COMMERCIAL QUOTATION`.** This is a hard requirement. Do not soften, translate away, or omit it.
- **No commercial quotation functionality in TPS.** No pricing-as-quote, no customer-facing price totals presented as an offer, no order/quote conversion. If someone asks for quotation features in TPS, reject and escalate — that is a new authority/domain, not a TPS enhancement.

## When you touch BOM/TPS

1. Confirm which BOM authority owns the data (Design = Reference, Project = Actual).
2. Keep `bomcalculation`/`tps` as capabilities — they read owners' data and compute/document; they never become the owner.
3. Preserve the lifecycle gate and the three distinct TPS operations.
4. Tests assert: unprotected → TPS rejected; title is exactly `NOT A COMMERCIAL QUOTATION`; no extra BOM type; shared structural invariants hold on both BOMs.
