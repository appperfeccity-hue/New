# OI-C12 investigation: connector and trim representation

**Status:** investigation complete. **Resolved by owner decision OD-C12 (2026-12-04)** in
`engineering-decisions.md`:
- PRIMARY classification;
- R1, a Product Truth role (`PANEL` / `SUPPORTING_PRODUCT`) supplied through G2;
- same-Zone anchor scope;
- PANEL-role counting.

Implementation is blocked until G2 incorporates the role. No code has changed. OD-Q33 is FROZEN.
**Constraints applied:**
- no fourth BOM classification;
- no new BOM authority, table, identity or module;
- no change to OD-Q33;
- the three concepts stay separate: the Primary panel, its supporting products (connectors and trims), and the
  PrimaryAnchorID.

**Principle (owner, 2026-12-04):** an anchor alone must never establish that a BOM line is a legitimate connector or
trim.

---

## 1. How does Product Truth identify connectors and trims?

**Finding: the governing documents define no identifier.**

| Source | What it says | Identifies connector/trim? |
|---|---|---|
| L3 BR-93, glossary | Connectors and trims are child BOM items of the Primary | No. It states the relationship, not how a SKU is recognised. |
| L3 §3.3 / Q-13 | Product Truth holds identity, the Family/Category/Profile/Variant masters, specifications, dimensions, geometry definition, coverage and similar | No such attribute is named. The full list is deferred to **G2** (Q-13). |
| L3 Q-19, BR-98, BR-99 | Product Truth owns each SKU's **permitted classifications** | No. Panels and connectors would both be permitted PRIMARY. |
| L3 BR-97 | Installation Products are cross-cutting and not a BOM class | No. This is a different concept; the `installation_product` flag must not be reused for it. |
| G3 CPD | Not supplied | Unknown |

**What the code has today:**

| Mechanism | Present | Usable as a governed identifier? |
|---|---|---|
| `permittedClassifications` | Yes | No: it does not separate panels from supporting products |
| Category Master codes (`CONN`, `TRIM` in dev sample data) | Yes | **No.** The codes are developer-invented sample data, and no rule gives a category a BOM meaning. Using them would be an undocumented convention. |
| `installation_product` flag | Yes | No (BR-97 is a different concept) |
| CPD technical parameters | Placeholder only | No (G3 missing) |

**Conclusion:** within the existing governed contracts, the system **cannot** tell a connector or trim from a Primary
panel. Any fix needs a Product Truth definition that comes from Q-13 / G2 or G3, or from an explicit owner decision.

## 2. Do connectors and trims keep PRIMARY classification?

**Finding: the sources point to PRIMARY, but do not state it as a rule for the line's classification.**

- The classes are fixed at PRIMARY, OPTION and ADD-ON (Q-19). A fourth class is excluded by your instruction and by
  BR-97's logic.
- The glossary reads: "PRIMARY: BOM classification for the primary wall-panel product; connectors and trims are its
  associated child BOM items."
- OPTION is described as lighting and functional products (BR-94), and ADD-ON as independent products (BR-95). Neither
  fits a connector or trim.

**Reading for the owner to confirm:** connector and trim lines carry classification **PRIMARY** as **supporting**
items. The OD-Q33 count ("one Primary BOM **panel** line per Zone") then applies only to the Primary **panel** line.
This matches the owner's wording "One Primary BOM panel line per Zone".

## 3. How are supporting products distinguished from Primary panels?

**Finding: they are not distinguished today, and this is the root cause of defect F-12.**

`BomValidator.checkPrimaryCounts` uses the presence of a PrimaryAnchorID as the only distinction. That breaks the
owner's principle: an anchor is a *relationship*, not a *product role*.

A distinction that stays inside existing governance would need all of the following:

1. **A product-role fact owned by Product Truth.** Every SKU that can carry PRIMARY would hold a role, for example
   *panel* or *supporting (connector/trim)*. Only `product` may define or change it (same ownership as BR-99).
   Product Truth defines it; Design and Project only read it through `product :: api`.
2. **Passed to BOM Calculation in the immutable request DTO**, just as `permittedClassifications` is today. BOM
   Calculation consumes the fact and never defines or stores it (BR-99, S2 §7.5).
3. **No change to the BOM classes, tables or identities.**

Possible sources for the role fact, any of which needs owner or contract approval:

| Option | Source | Notes |
|---|---|---|
| R1 | A Product Truth attribute defined in G2 (Q-13) | Preferred if G2 defines it; NOT AUDITABLE until G2 arrives |
| R2 | A parameter in the frozen CPD (G3) with `persistenceOwner: product` | Fits CPD ownership; needs G3 |
| R3 | An owner decision to treat specific Category Master codes as supporting products | Uses existing master data; the owner must name the codes, and it is weaker because master data is editable |

## 4. Must anchors reference a Primary in the same Zone?

**Finding: not stated by the sources.**

- BR-93 says the child relationship is "a BOM relationship, not a geometric one".
- BR-101 checks combinations at Zone, Layout and BOM level.
- Neither requires a child's anchor to be in the same Zone.

**Current code:** the anchor must reference an *owning* PRIMARY line (one with no anchor of its own) in the **same
Layout** (`ANCHOR_SCOPE`). The same Zone is **not** required: a Z2 OPTION or connector line can anchor to a Z1
Primary today.

This same-Layout scope is part of A-18 and is **unresolved**. Owner decision needed: same Zone, same Layout, or
either.

## 5. How would the BOM validator verify these independently?

If the role fact exists (Section 3), the validator could check each of the following on its own, without depending
on the anchor:

| Check | Rule |
|---|---|
| Owning Primary = PRIMARY line whose SKU role is **panel** | Counted for OD-Q33 one-per-Zone and three-distinct-per-Layout, **with or without an anchor** |
| A PRIMARY line whose SKU role is panel must **not** carry an anchor | Closes F-12 |
| A PRIMARY line whose SKU role is supporting **must** carry an anchor to a panel line | BR-96a, AC-35 |
| The anchor target must be a panel line (in the scope decided in Section 4) | BR-96 |
| OPTION must anchor to a panel line; ADD-ON stays independent | BR-96a, BR-96b (unchanged) |

Zone completeness stays with Design and Project validation (OD-Q33).

## 6. Decisions needed from the owner to close OI-C12 / C-12

1. **Classification:** confirm that connector and trim lines carry PRIMARY as supporting items (Section 2).
2. **Role source:** choose R1, R2 or R3, or supply the G2/G3 definition (Section 3). For R3, name the codes.
3. **Anchor scope:** same Zone, same Layout, or either (Section 4).
4. **Counting:** confirm that OD-Q33's one-per-Zone and three-per-Layout counts apply to **panel** PRIMARY lines
   only, and that supporting PRIMARY lines are excluded **because of their Product Truth role, never because of an
   anchor**.

Once these are decided, C-12 can be implemented as one corrective change with regression tests. Until then, F-12
stays FAIL.
