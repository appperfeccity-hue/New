# 05 — Database and Query Review

| | |
|---|---|
| **Date** | 2026-12-05 |
| **Status** | **No schema, migration or query changed.** The index migration below is **submitted for review, not applied**. The concurrency correction is a **proposal awaiting authorization**. Historical migrations V1–V6 are not touched |

## 1. Query inventory vs. existing indexes

Method: every derived query and `@Query` in `*Repository.java` was compared with the PKs, UNIQUE constraints and
indexes in V1–V6. There is no `CREATE INDEX` in any migration. PostgreSQL does not index FK columns automatically.
A UNIQUE constraint does create an index usable for its leading column(s).

| Query (repository) | Predicate / order | Covered by | Gap |
|---|---|---|---|
| `LayoutRepository.findByDesignIdOrderByPosition` | `design_id` | UNIQUE (design_id, label) | — |
| `ZoneRepository.findByLayoutId…` / `findByLayoutIdIn…` | `layout_id` | UNIQUE (layout_id, face_index) | — |
| `PlacementRepository.findByZoneIdInOrderByPlacementId` | `zone_id IN (…)` | **none** | **IX-1** |
| `ReferenceBomLineRepository.findByDesignIdOrderByLineNo`, `deleteAllForDesign` | `design_id` | UNIQUE (design_id, line_no) | — |
| `ReferenceBomLineRepository.deleteAllForLayout`; FK cascade from `layout` | `layout_id` | **none** | **IX-2** |
| FK cascade `reference_bom_line.zone_id` (zone deletion on geometry reset) | `zone_id` | **none** | **IX-3** |
| `DesignTemplateRepository.findByStatusOrderByPublishedAtDesc` (published library) | `status`, `published_at` | **none** | **IX-4** |
| `Project{Layout,Zone,Placement}Repository.findByConfigurationDesignId…`, `ActualBomLineRepository.*` | `configuration_design_id` | UNIQUE (configuration_design_id, …) | — |
| `SiteAdaptationRepository.findByConfigurationDesignIdOrderById` | `configuration_design_id` | **none** | **IX-5** |
| `ProjectTpsDocumentRepository.findByConfigurationDesignIdOrderByRequestedAtDesc` | `configuration_design_id`, `requested_at` | **none** | **IX-6** |
| `SkuRepository.findByStatusOrderBySkuIdAsc` | `status` | **none** | **IX-7** |
| `SkuRepository.findByFamilyCodeAndCategoryCodeAndProfileCodeAndStatus…` | family, category, profile | UNIQUE identity (family, category, profile, variant) prefix | — |
| `product.sku` FKs to category/profile/variant masters | — | none | Not proposed: master rows are never deleted (retirement only) and are not used as lookup keys from the master side |

## 2. Proposed migration — **FOR REVIEW, NOT APPLIED**

Proposed file name: `backend/src/main/resources/db/migration/V7__secondary_indexes.sql`. It is additive only, adds
one index per module schema, and makes no cross-schema reference. **It has not been added to the repository.**

```sql
-- V7: secondary indexes for FK and filter columns (audit D-08). Additive; no data change.
-- design
CREATE INDEX IF NOT EXISTS ix_placement_zone            ON design.placement (zone_id);                      -- IX-1
CREATE INDEX IF NOT EXISTS ix_reference_bom_line_layout ON design.reference_bom_line (layout_id);           -- IX-2
CREATE INDEX IF NOT EXISTS ix_reference_bom_line_zone   ON design.reference_bom_line (zone_id);             -- IX-3
CREATE INDEX IF NOT EXISTS ix_design_template_status_published
                                                         ON design.design_template (status, published_at DESC); -- IX-4
-- project
CREATE INDEX IF NOT EXISTS ix_site_adaptation_cfg        ON project.site_adaptation (configuration_design_id); -- IX-5
CREATE INDEX IF NOT EXISTS ix_project_tps_document_cfg   ON project.project_tps_document (configuration_design_id, requested_at DESC); -- IX-6
-- product
CREATE INDEX IF NOT EXISTS ix_sku_status                 ON product.sku (status, sku_id);                    -- IX-7
```

### Review points for the approver

1. **Volumes are unknown.** The pilot tables are small, so the benefit is chiefly FK-cascade and delete cost plus
   future growth. No benchmark was run, and no performance claim is made.
2. **Locking.** Plain `CREATE INDEX` takes a SHARE lock on each table while it builds. With pilot volumes this is
   short. For a large production table, `CREATE INDEX CONCURRENTLY` would be needed, which Flyway must run outside a
   transaction (a separate migration with `executeInTransaction=false`).
3. **Not included, by design.** No index on `project_configuration.created_by`. It is only needed if data-level
   authorization option S-A or S-C is chosen (report 02), and it should be proposed together with that change.
4. **Verification plan, once approved:**
   - `mvn verify` (Flyway applies V1–V7 on Testcontainers; `ddl-auto: validate`);
   - `\di design.* project.* product.*` on the probe DB;
   - `EXPLAIN` of the IX-1 and IX-4 queries.

## 3. R-01 — Actual BOM lifecycle race (confirmed) — correction proposal

| Field | Content |
|---|---|
| Finding ID | R-01 (risk in the audit; **confirmed** in Phase 1) |
| Original audit reference | Report 4 R-01; Report 5 DB-3; Report 7 P0-4 |
| Root cause | `ProjectService.saveActualBom` reads the configuration and checks `PREPARED` (`preparing`), then runs `deleteAllForProject` and `saveAll`. `validate`, `approve` and `protect` read and update the same row. Nothing serializes them: there is no `@Version`, no `SELECT … FOR UPDATE`, and no DB trigger guarding protected lines. Under READ COMMITTED a save that checked the state before protection can write after it |
| Evidence | Baseline 01 §2.3: final state PROTECTED with lines changed and deleted after protection |
| Actual correction | **None.** Proposal below, awaiting authorization |
| Remaining risk | The protected Actual BOM, the input to the TPS, can differ from what was approved and protected |

### 3.1 Options

| Option | Mechanism | Schema change | API change | Outcome for the reproduced race |
|---|---|---|---|---|
| **CC-1** Pessimistic row lock | Every mutating `ProjectService` method loads the configuration with `@Lock(PESSIMISTIC_WRITE)` (`SELECT … FOR UPDATE`) before its state check | None | None | The save and protect serialize. Either the save completes first and protect then validates the saved lines, or protect completes first and the save then receives **409 PROJECT_LOCKED** |
| **CC-2** Optimistic `@Version` | Version column on `project_configuration`; every BOM write bumps it | New migration (additive column) | None needed for R-01 (409 on conflict). To prevent *lost updates between two editors*, the client must send the version it read (If-Match), which **is** an API contract change | Conflicting transaction fails with a 409 |
| **CC-3** DB trigger (defence in depth) | Trigger on `project.actual_bom_line` that rejects INSERT/UPDATE/DELETE when the configuration is PROTECTED (same pattern as the V2 product triggers) | New migration | None | The late save fails inside the DB. It does **not** stop VALIDATED/APPROVED from being bypassed by an in-flight save, so it is not sufficient alone |

**Recommendation:** **CC-1**, plus a deterministic concurrency integration test that reproduces §2.3 with a table
lock on the Testcontainers database. **CC-3** is optional as defence in depth (P2-3).

**Business decision required?** No new business rule is needed for R-01. CC-1 enforces the immutability the code
already intends (A-08 / Q-17; A-08 itself remains REQUIRES APPROVAL). **One decision is required only if the owner
wants it:** whether two users editing the same PREPARED Actual BOM must get a stale-write rejection instead of
last-writer-wins. That needs CC-2 with an API contract change and is a G2 / contract question. It is **not** proposed
here as part of R-01.

### 3.2 Same pattern elsewhere (not probed — unverified risks)

| Location | Race | Status |
|---|---|---|
| `ProjectService` dimensions, placements, adaptations, `copyReferenceBom` (all through `preparing`) | Write after protection | Same root cause; **not probed** |
| `DesignService.saveReferenceBom` / placement edits (through `editable`) vs. `publish` | Reference BOM changed after publication | Same pattern; **not probed** |
| `SkuService` updates vs. design publication | Relevant to ADR AB-01 (role lock), which already specifies `FOR UPDATE` ordering | Covered by the ADR proposal |

CC-1 applied in `DesignService` (locking `design_template`) would cover the design case the same way. It too awaits
authorization.

## 4. Other database items

| ID | Item | Status |
|---|---|---|
| DB-2 | Protected Actual BOM immutability only in the service | Covered by CC-3 proposal |
| DB-4 | Product Role absent | Report 04 (blocked) |
| DB-5 | Default DB password fallback in `application.yml:7` | Report 02 §2; plan only |
