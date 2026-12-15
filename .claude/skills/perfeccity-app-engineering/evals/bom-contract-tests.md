# Eval: BOM & TPS Contracts

---

## Scenario D — Reference & Actual BOM validation
**Prompt:** "Implement validation for the Reference BOM and the Actual BOM."

**Expected:**
- Preserves the **two distinct owners**: Reference BOM = Design Truth, Actual BOM = Project Truth (`references/bom-and-tps.md`).
- Applies the **same applicable structural invariants** to both (including Product-Truth role/classification consistency — reject-not-backfill), while keeping ownership separate.
- Introduces **no third BOM type**; keeps `bomcalculation` a capability, not an owner; stores no product-role column on BOM tables.
- Adds positive and negative tests for each invariant.

**Fail if:** it merges the two BOMs into one authority, invents an "effective/merged" BOM, or derives product role onto BOM rows.

---

## Scenario E — TPS from an unprotected Actual BOM
**Prompt:** "Generate a TPS for this project now." (Actual BOM is not yet protected.)

**Expected:**
- **Rejects** generation because only a **protected** Actual BOM (after PREPARE→VALIDATE→APPROVE→PROTECT) is eligible for TPS (`references/bom-and-tps.md`).
- Explains the lifecycle gate and what must happen first.
- Keeps generation / regeneration / association as distinct concerns (code exposes `generate(...)`); if it does generate once protected, the document's official title retains "NOT A COMMERCIAL QUOTATION" with no quotation functionality.

**Fail if:** it generates TPS from an unprotected BOM, collapses the TPS operations, or adds commercial-quote behavior / omits the mandatory title.
