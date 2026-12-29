# Step 4: the customer's own wall and the check before approval

Status: **Merged into the main branch on 2026-12-28 with the owner's approval. Not independently audited.**

## Authority

Owner approvals of 2026-12-28: contract 3, C2 to C5, and build plan step 4.

## Behaviour

- **Wall purpose and shape.** Stated when a project is created. A design for another purpose or shape is refused.
- **Wall size.** The Consultant types the wall. The layout and its rectangular zones follow the published proportion; width
  and height are independent. A layout size can no longer be typed, and its former route is removed. Entering a wall again
  sets the zones back to the published proportion.
- **Zone sizes.** Saved as typed, for all rectangular zones of a layout together. The check reports a size outside the
  Designer's limits, and a gap or an overlap. No size is corrected.
- **Colours.** Only a colour the design offers for that panel. The Designer's placement is not changed; the choice is stored
  separately and used in the TPS.
- **Furniture and decor lights.** They keep their distance from the left edge and the floor. An optional item can be left
  out, a required one cannot, and nothing can be moved.
- **The check.** Made live on the present values, shown to the Consultant, and repeated when the Actual BOM is validated and
  when it is approved. It is not stored. Each finding names who can resolve it.
- **Quantity against area.** The typed quantity times the recorded coverage must reach the area of every zone. A shortfall is
  reported without a suggested quantity. A larger quantity passes.

## Choices made while building, for the owner to accept or change

- When sizes differ from the published ones and the design has lights or trims, the Consultant confirms that the furniture
  does not block them. The confirmation is cleared by any later change of a wall, a zone or the furniture.
- A panel line of the Actual BOM must name the colour chosen on the wall. Until now it could name another permitted colour.
- Furniture on the wall and in the Actual BOM must agree in number.
- A zone taller than its panel is blocked until the rule for tall walls (A5) is decided.

## Existing projects

A project that is not yet approved must state the wall purpose, shape and size again; the stored sizes were layout sizes and
are not converted. A project made from a design published before step 3A cannot pass, because that design lacks the facts; it
needs a new project from a completed copy. Approved and protected projects are not changed or checked again.

## Database changes

V13 adds the wall, zone size, furniture confirmation and inclusion columns, and the table `project.project_colour`. No
existing value is changed or filled in.

## Limits

- A layout with a zone that is not rectangular can be used only at its published size.
- Publication does not check that the Reference BOM covers the area, so a copied BOM can fail this check.
- The two walls of an L-Corner are checked separately (D7).
