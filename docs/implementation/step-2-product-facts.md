# Step 2: Product Role, colour links and clearances

Status: **Merged into the main branch on 2026-12-28 with the owner's approval. Not independently audited.**

## Authority

Owner approvals of 2026-12-28: build plan step 2, and these answers.

| Open item in the repository | Owner answer |
|---|---|
| ADR AB-01 (role lock at publication) | Approved, with lock scope ADR-Q1 = products used as PRIMARY. Locks stay after a design is withdrawn (ADR-Q3). The lock stores no Design data (ADR-Q2) |
| Q-ROLE-1 (what an OPTION may attach to) | A wall panel only |
| MIG-02 (existing records that break the rules) | Report only. New publishing and new BOM approvals follow the rules |
| MIG-01, Q-ROLE-2 (products with no role) | Existing products start with no role, a person assigns each one, and PRIMARY use is refused until then (contract 1, build plan step 2) |
| G2-R10 (placing trims and connectors in a zone) | Permitted; they never count as the panel (owner decision 2026-12-26, build plan step 2) |

The G2 amendment and ADR AB-01 still read "draft" and "proposed". They are governance documents, so this branch does
not edit them.

## Behaviour

- **Role.** Admin assigns PANEL or SUPPORTING_PRODUCT. Without it a product is refused as a PRIMARY placement or BOM
  line. The application never proposes a value.
- **Lock.** Publishing locks the role of every product the design uses as PRIMARY, in the same transaction. After that
  the role and the PRIMARY permission cannot change. The service refuses it with 409, and so does the database.
- **Counting (F-12, F-13).** Only panels count towards one per zone and three per layout. An attachment no longer hides
  a second panel. A zone with only a trim is incomplete.
- **Attachments (F-06).** A trim or connector must be attached to a panel in the same zone. It must state its zone.
- **Colours.** Two products are colours of one product only when Admin links them. The link is refused if family, size,
  coverage, unit, material, classification, role or clearance differ, and linked products cannot drift apart later.
  The `/variants` list now returns these links; it no longer reads code parts.
- **Clearance.** Not recorded, not needed, or five sizes (left, right, above, below, front). An add-on with no statement
  blocks publishing.

## Database change (V8)

Adds columns to `product.sku` and the table `product.sku_role_lock`. No existing value is changed or guessed. V101 fills
in the development sample products only.

`application-dev.yml` now sets `spring.flyway.out-of-order: true`. Sample data is numbered V100, so an existing
development database refused to start once V7 was added in step 1. The setting applies to the `dev` profile only.

## Existing records

`step-2-old-records-report.sql` is read-only and lists what breaks the new rules. Designs published before this step
stay available. Their products are locked only when a design that uses them is next published.

## Limits

- Clearances are recorded and required here, but not checked against geometry. That comes with steps 3 and 4.
- Whether an add-on truly needs clearance is Admin's statement. The application only checks that one was made.
