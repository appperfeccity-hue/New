# Step 3B: furniture and decor lights on the wall

Status: **Merged into the main branch on 2026-12-28 with the owner's approval. Not independently audited.**

## Authority

Owner approvals of 2026-12-28: decision 4a, contract 2, C1, build plan step 3B, the Profile or Cove check, and this
wording of BR-30:

> Every panel, trim, connector and OPTION item belongs to one zone. Furniture and decor lights (ADD-ON) are placed on the
> wall, outside zones.

Specification v1.25 still holds the earlier wording. It changes only through its own controlled revision.

## Behaviour

- **Position.** The bottom-left corner of the product, from the bottom-left corner of the wall. The size comes from Product
  Truth; a product with no width or height cannot be placed.
- **Permitted.** Crossing zones and extending past the layout.
- **Refused when saved, and checked again at publication.** Past the wall, overlapping another item, a recorded side
  clearance that is not free or not within the wall, or no required or optional mark.
- **Lights and trims.** Their real extent is not stored, so the application cannot measure a collision. The Designer
  confirms for each item that it does not block their installation, access or use. If a placement or the lighting type
  changes, every confirmation is cleared and must be made again.
- **Lighting type.** Admin records for each OPTION product: not a light, Profile or Cove. A product with nothing recorded,
  or a light of another type than the design states, blocks publication.
- **Older designs.** A draft or copy with furniture in a zone keeps it, but cannot be published until it is on the wall and
  its Reference BOM line names no zone.
- **Projects and TPS.** The project keeps a read-only copy, and the TPS lists each item as "On wall". This was added here,
  ahead of steps 4 and 5, because furniture would otherwise be missing from the installation document. Leaving out an
  optional item comes with step 4.

## Database changes

V10 adds `product.sku.option_lighting`, V11 the table `design.wall_item`, V12 the table `project.project_wall_item`. No
existing value is changed or filled in.

## Limits

- The two walls of an L-Corner are checked separately. A deep item near the corner of one wall can still meet an item on
  the other wall (open decision D7).
- Front clearance is recorded and shown in Product Truth. On one wall it is free as long as nothing overlaps the item.
- The application does not yet compare the items on the wall with the ADD-ON lines of the BOM.
- Positions in a project are those of the published design. They are checked against the customer's wall in step 4.
