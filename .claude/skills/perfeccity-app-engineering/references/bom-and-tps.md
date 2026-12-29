# BOM & TPS Contracts

Sources: `docs/implementation/step-5-quotation-and-tps.md`, `docs/decisions/engineering-decisions.md` (OD-Q33, OD-C12). Modules: `bomcalculation` and `tps` (capabilities); ownership stays in `design` and `project`.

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
- The check before approval, and the product details frozen at protection: `docs/implementation/` steps 4 and 5. Read them before changing snapshot or regeneration logic.

Never short-circuit the gate: generating TPS from an unprotected Actual BOM must be **rejected** (Eval Scenario E).

## Approved BOM list

| Term | Meaning | Where |
|---|---|---|
| Approved BOM list | Product codes, names and typed quantities of an approved Actual BOM. No prices. The API path is still `quotation-list` | Application |
| Commercial quotation | The priced offer the customer accepts | Outside |

The application stores only the confirmation that the quotation was accepted and the payment verified.

## TPS — technical planning document

- Ownership split, preserve it:
  - **Project** owns the TPS *association* and *history*.
  - **TPS module** owns the technical planning *documents*.
  - Orchestration *coordinates* operations; it is not an authority.
  - TPS must **not** become another Project authority.
- Keep these **concerns distinct** — do not merge them. Verify actual method names against the code before relying; at this commit the TPS module exposes `generate(...)` and an internal `assemble(...)`:
  - **generation** — produce a TPS from a protected Actual BOM (`TpsGenerationApi.generate`).
  - **download** — open an existing TPS document. It never changes.
  - **regeneration** — create another document, with its own number, from the same protected project and the product details frozen at protection. It must never read present Product Truth for those details (`docs/implementation/step-5-quotation-and-tps.md`).
  - **older projects** — a project protected before step 5 has no frozen details. Its TPS prints present details and says so. Do not extend this exception.
  - **a new protected BOM for the same project** — not supported. A protected BOM cannot be reopened.
  - **association** — associate a TPS with a project and record history (Project-owned).
- **Official document title** (constant `TpsGenerationApi.OFFICIAL_TITLE`): "TECHNICAL PRODUCTION SPECIFICATION — NOT A COMMERCIAL QUOTATION". Hard requirement: the title must **retain** the clause "NOT A COMMERCIAL QUOTATION" and TPS must carry no commercial-quotation functionality. Do not soften, translate away, or omit it.
- **No commercial quotation functionality in TPS.** No pricing-as-quote, no customer-facing price totals presented as an offer, no order/quote conversion. If someone asks for quotation features in TPS, reject and escalate — that is a new authority/domain, not a TPS enhancement.

## When you touch BOM/TPS

1. Confirm which BOM authority owns the data (Design = Reference, Project = Actual).
2. Keep `bomcalculation`/`tps` as capabilities — the owner sends them the data and they compute or document it; they never read or become the owner.
3. Preserve the lifecycle gate and the distinct TPS operations.
4. Tests assert: unprotected → TPS rejected; title retains "NOT A COMMERCIAL QUOTATION" (full official title "TECHNICAL PRODUCTION SPECIFICATION — NOT A COMMERCIAL QUOTATION"); no extra BOM type; shared structural invariants hold on both BOMs.
