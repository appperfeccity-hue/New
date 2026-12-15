# Data model: persistence ownership (as built)

One PostgreSQL database, one schema per owning module (L3 §10.1, DR-02). Each Flyway migration touches only its
owner's schema (DR-37). No foreign key crosses a schema boundary.

| Schema | Owner | Migration(s) | Tables |
|---|---|---|---|
| `security` | Security | V1 | `app_user` |
| `product` | Product | V2 (+ V100 dev sample data) | `product_family`, `product_category`, `product_profile`, `product_variant`, `sku`, `sku_permitted_classification` |
| `design` | Design | V3 | `design_template`, `layout`, `zone`, `placement`, `reference_bom_line` |
| `project` | Project | V4 | `project_configuration`, `project_layout`, `project_zone`, `project_placement`, `site_adaptation`, `actual_bom_line`, `project_tps_document` |
| `tps` | TPS | V5, V6 | `tps_document` (technical artifact metadata only) |
| — | BOM Calculation | — | none: BOM Calculation owns no BOM persistence (S2 §7.5) |
| — | Infrastructure | — | none: technical configuration only (DR-20) |

Exactly two BOM records exist: the Designer-owned Reference BOM (`design.reference_bom_line`) and the
Consultant-owned Actual BOM (`project.actual_bom_line`) (AC-25).

The Project-to-TPS association and the protection reference are held only in `project.project_tps_document`
(DR-16, DR-21). V6 removed the duplicated copy from `tps.tps_document` (C-01).

CPD parameter persistence ownership (AC-23, AC-41) cannot be documented until the frozen CPD (G3) is supplied.
