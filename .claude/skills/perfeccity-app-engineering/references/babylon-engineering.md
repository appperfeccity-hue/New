# Babylon Engineering

`@wallcraft/babylon-core` is the project's Babylon.js rendering foundation. A dedicated `babylonjs-engine` skill is also installed in this repo for engine mechanics; load it for Babylon API detail.

## The one rule that matters architecturally

**Babylon is a shared, stateless rendering foundation. It is not a business authority.** `@wallcraft/babylon-core` must not own or become the source of truth for product, design, or project data.

- Geometry *ownership and rules* live in the backend domain cores (`geometry-contracts.md`): Product Core, Design Core, Project Core. Babylon *renders* that geometry; it does not define it.
- Do not store canonical dimensions, placements, or BOM data inside the renderer as authority. The renderer receives data from the owning module (via the frontend's API consumption) and displays it.
- Rendering must **reflect** domain validation (e.g. an immutable authored placement is not draggable), never **replace** it. A user cannot gain a forbidden capability just because the 3D view technically allows a gizmo.

## Engineering discipline

- Keep `@wallcraft/babylon-core` reusable and free of project-specific business logic; project/design specifics belong in their own layers consuming the core.
- Follow the existing core's patterns (scene setup, disposal, resource management). Dispose scenes/meshes/materials to avoid leaks.
- For headless/screenshot validation use the pre-installed Chromium (`--headless --no-sandbox`, `executablePath` only if a pinned Playwright needs it); `deviceScaleFactor: 2` for human-facing screenshots.

## Traps

- "Let's cache the placement coordinates in the Babylon scene and edit them there" — makes the renderer an authority and can bypass placement immutability. Reject.
- "Compute the BOM from the mesh count in the scene" — makes rendering a BOM authority. Reject; BOM comes from the owning module (`bom-and-tps.md`).
