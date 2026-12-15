# Database Engineering

PostgreSQL 16, Flyway migrations, one database for the whole modular monolith. Companion skills: `postgres-pro`, `ecc:postgres-patterns`, `ecc:database-migrations`.

## One database, module-owned schemas

Migrations in the project's Flyway location. Current applied baseline (confirm against the tree):

| Migration | Scope |
|---|---|
| `V1__security_schema.sql` | security |
| `V2__product_schema.sql` | product |
| `V3__design_schema.sql` | design |
| `V4__project_schema.sql` | project |
| `V5__tps_schema.sql` | tps |
| `V6__tps_remove_duplicated_association.sql` | tps fix |

> A higher-numbered migration you may have seen in a *patch* or a *provisional* package is **not** in the repository unless it appears in the Flyway directory at the current commit. Do not assume `V7+` exists or describe it as applied.

## Migration rules

- **Never edit an applied migration.** Add a new forward migration with the next version number. Match the existing naming pattern (`V<n>__<snake_case>.sql`).
- Each schema change is owned by the module that owns the data (`module-boundaries.md`). Product attributes live in the product schema; do not add a product-role column to BOM tables (invariant 5).
- Enforce invariants at the database where the contract requires it (constraints, triggers, foreign keys) — a DB-level guard is the backstop when a caller bypasses the service layer. A *constraint that rejects* an invalid combination is correct; a trigger that **backfills/derives** another attribute violates the independence rule (`product-truth.md`).
- Preserve referential identifiers the domain depends on (`sourceDesignId`, `sourcePublicationReference`, `configurationDesignId`).
- Maintain data integrity and backward compatibility; plan for existing rows. Destructive changes (drop/rename/narrow) need explicit approval and a data-preservation plan.

## Sample / seed data

- Sample data (e.g. a high-numbered `V1xx__*_sample_data.sql`) is for dev/test profiles only; keep it out of production migration paths and do not let tests depend on prod data assumptions.

## Verify (Stage 5)

- Test migrations with Testcontainers (real Postgres), not an in-memory substitute. Confirm the migration applies cleanly on top of the existing baseline and that integrity constraints behave (reject bad combinations; do not backfill).
- Run in a disposable copy for investigation/audit tasks. Record actual output. (Eval Scenario G.)
