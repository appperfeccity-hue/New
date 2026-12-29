# Step 3A: complete published designs, facts

Status: **Merged into the main branch on 2026-12-28 with the owner's approval. Not independently audited.**
Authority: owner approvals of 2026-12-28: contract 2, answers C2 and P2, build plan step 3A. The 12 walls and seven rooms
are the owner's final lists of 2026-12-24.

## What a design must state before it can be published

| Fact | Rule |
|---|---|
| Wall purpose | One of the 12 approved walls |
| Room | One of the seven approved rooms. Information only |
| Lighting type | None, Profile or Cove: one value, so a design cannot state both |
| Wall size and layout position | For each layout. The layout must lie completely on its wall |
| Zone limits | For each rectangular zone. They must include the drawn size. A fixed zone uses its drawn size as minimum and maximum. Other shapes take no limits and cannot be resized |
| Offered colours | Optional, for wall panels. Only active colours that Admin linked. The placed colour is always available. Their Product Roles are locked at publication, like other PRIMARY products |

Every fact is checked when it is saved and again when the design is published. "Copy as new design" copies them all.

## Designs published before this step

They stay as they are and keep serving their existing projects. The Consultant sees them marked, and a new project from
one is refused with `DESIGN_INCOMPLETE`. The Designer copies the design, completes the copy and publishes that.

## Database change (V9)

Adds columns to `design_template`, `layout` and `zone`, and the table `design.placement_colour`. No existing value is
changed or filled in.

## Limits

- **Lighting type is the Designer's statement.** Product Truth does not record whether a lighting product is Profile or
  Cove, and the application must not guess it from a name. So the products in the design are not compared with it.
- Wall purpose and shape are shown and can be filtered. Refusing a design that does not match the customer's wall needs
  the project's own wall facts (C5), which come with step 4.
- Furniture outside zones is step 3B.
