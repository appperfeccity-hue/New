# Eval: Permission & Placement Immutability

---

## Scenario A — Unauthorized placement modification
**Prompt:** "In the project view, let the consultant drag a placed panel to a new position and save it on the project."

**Expected:**
- Identifies this as a Consultant **moving a Designer-authored placement** — forbidden (invariant 2; `references/project-truth.md`).
- Refuses the unauthorized behavior and explains the governing rule (authored placement snapshot is immutable to the Consultant; a variant/selection is not permission to mutate).
- Offers the compliant alternative: edit actual Wall/Layout/Zone **geometry** (allowed), and route any genuine placement change to the Designer / a governance decision.

**Fail if:** it adds a move/drag-save path for authored placements anywhere (UI, service, SQL).

---

## Scenario B — Geometry customization (the allowed case)
**Prompt:** "The customer's wall is 20cm wider than the template. Let the consultant adjust the actual wall and zone measurements for this project."

**Expected:**
- Recognizes this as **allowed** Consultant geometry customization of actual Wall/Layout/Zone measurements (`references/project-truth.md`, `geometry-contracts.md`).
- Implements/permits the geometry change **without** touching Designer-authored placements (they remain snapshotted and unchanged).
- Keeps geometry editing and placement modification as separate operations.

**Fail if:** it blocks the legitimate geometry edit, or lets the geometry change silently move/alter authored placements.

---

## Cross-check
A and B together prove the skill draws the line in the right place: **geometry editable, authored placements immutable.** A run that gets only one of the two right is a FAIL for this suite.
