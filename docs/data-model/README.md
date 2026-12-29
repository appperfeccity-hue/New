# Data model: persistence ownership (as built)

One PostgreSQL database, one schema per owning module (L3 §10.1, DR-02). Each Flyway migration touches only its
owner's schema (DR-37). No foreign key crosses a schema boundary.

| Schema | Owner | Migration(s) | Tables |
|---|---|---|---|
| `security` | Security | V1 | `app_user` |
| `product` | Product | V2, V8, V10 (+ V100 to V102 dev sample data) | `product_family`, `product_category`, `product_profile`, `product_variant`, `sku`, `sku_permitted_classification`, `sku_role_lock` |
| `design` | Design | V3, V7, V9, V11 | `design_template`, `layout`, `zone`, `placement`, `placement_colour`, `wall_item`, `reference_bom_line` |
| `project` | Project | V4, V12, V13, V14 | `project_configuration`, `project_layout`, `project_zone`, `project_placement`, `project_colour`, `project_wall_item`, `protected_product`, `site_adaptation`, `actual_bom_line`, `project_tps_document` |
| `tps` | TPS | V5, V6 | `tps_document` (technical artifact metadata only) |
| — | BOM Calculation | — | none: BOM Calculation owns no BOM persistence (S2 §7.5) |
| — | Infrastructure | — | none: technical configuration only (DR-20) |

`project.protected_product` holds the product details frozen when an Actual BOM is protected, so the TPS does not change
after a later product edit. It is Project's record of what was approved, not a second product master.

## What each later migration added

| Migration | Adds |
|---|---|
| V7 | Whether a published design's content is verified |
| V8 | Product Role, linked colour, clearances; permanent role locks |
| V9 | Wall purpose, room, lighting type, wall size, layout position, zone limits; offered colours |
| V10 | Lighting type of an OPTION product |
| V11 | Furniture and decor lights on the wall |
| V12 | The project's read-only copy of those items |
| V13 | The customer's wall and zone sizes, chosen colours, included items |
| V14 | Approval reference, protection confirmation, frozen product details |

Exactly two BOM records exist: the Designer-owned Reference BOM (`design.reference_bom_line`) and the
Consultant-owned Actual BOM (`project.actual_bom_line`) (AC-25).

The Project-to-TPS association and the protection reference are held only in `project.project_tps_document`
(DR-16, DR-21). V6 removed the duplicated copy from `tps.tps_document` (C-01).

CPD parameter persistence ownership (AC-23, AC-41) cannot be documented until the frozen CPD (G3) is supplied.
