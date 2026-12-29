# Database Engineering

PostgreSQL 16, Flyway migrations, one database for the whole modular monolith.

## One database, module-owned schemas

Each module owns one schema: `product`, `design`, `project`, `tps`, `security`. No foreign key or migration crosses a schema.

Migrations V1 to V14 are on the main branch. `docs/data-model/README.md` lists the tables and what each migration added. Check the Flyway folder for the next free number; do not assume it, and do not describe a migration from an unmerged branch as applied.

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
