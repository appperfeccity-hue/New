# Design Truth

**Owner:** Designer authority. **Module:** `design` (`design/api`, `design/internal`).

Design Truth authors **reusable** designs. The Designer creates the design once; a published Design remains the authoritative source for its authored composition.

## Responsibilities

Reusable Design Template; Design Composition; Wall and Layout structure; Zone definitions; **Placement definitions** (SKU references, positions, orientations); design patterns; **Reference BOM**; design publication.

## Authoritative rules

- `docs/decisions/engineering-decisions.md` (OD-Q33, OD-C12) — panel limits per zone and layout, trims and connectors, BOM lines.
- `docs/implementation/` steps 1, 2, 3A and 3B — publication, Product Role, design facts, and furniture on the wall.

## Placements are authored here — and become immutable downstream

The placements a Designer authors (which SKU/variant, where, at what orientation, with what notes) are **Design Truth**. When a Project consumes a published design, those authored placements are snapshotted and are **immutable to the Consultant** (see `project-truth.md`, invariant 2). Design is where placements are *created and changed*; Project is where they are *consumed and protected*, never edited.

## Consumes Product Truth; never owns it

- Design references SKUs; it does not copy or re-master product attributes. Read product data through `product/api`.
- Compatibility, geometry constraints, placement constraints, and design integrity are Design-Core concerns computed from consumed Product Core data plus Designer inputs (`geometry-contracts.md`).

## Publication

- Publication makes a design the authoritative, referenceable source. Preserve the reference identifiers that downstream consumers depend on — notably `sourceDesignId` and `sourcePublicationReference` (and `configurationDesignId` on the Project side). Do not rename, repurpose, or drop them.
- Publication integrity is a tested invariant: a published design's authored composition must not change underneath its consumers. A published or withdrawn design never changes. "Copy as new design" creates a draft with its own code, and only that draft is edited. Publishing it creates a separate publication. Existing projects keep the publication they were made from. Do not add design versions.

## Hard "do not" list

- Do not let Design own a product master or persist canonical product attributes.
- Do not let consultants/Project author or mutate reusable designs (that authority is the Designer's).
- Do not break `sourceDesignId` / `sourcePublicationReference` continuity.
