# Step 5: quotation list, protection and a fixed TPS

Status: **Merged into the main branch on 2026-12-28 with the owner's approval. Not independently audited.**

## Authority

Owner approvals of 2026-12-28: decision 2, contracts 4 and 5, and build plan step 5. Who approves the Actual BOM (A1) is not
decided; the Consultant still does, as before.

## Behaviour

- **Approval reference.** `APPR-<project>-<number>`, a new number at every approval. Reopening removes it. Only the count is
  kept, not earlier versions of the BOM (BR-87).
- **Quotation list.** A PDF for an approved BOM: approval reference, project, product code, name, quantity and unit. The typed
  quantities of the same product are added up; nothing else is calculated. No price. The list is not stored.
- **Protection.** The person confirms that the customer accepted the quotation and that payment was verified. The application
  stores this statement with the person's name and time, and no payment.
- **TPS.** Product details are copied when the BOM is protected, so a later product edit does not change the document. It adds
  the customer's wall beside the published one, zone sizes beside the published ones, and the approval reference. Furniture
  and chosen colours were already printed.

## Choices made while building, for the owner to accept or change

- The person also enters the approval reference stated in the accepted quotation. A reference that is no longer current is
  refused, so a cancelled quotation cannot lead to protection.
- The TPS states where the layout starts on the customer's wall: the published position in proportion to the wall, as the
  Consultant screen already shows it. Contract 4 does not list this.
- The quotation list stays available after protection.

## Existing projects

- Approved: receives reference number 1, so it needs no new approval.
- Protected: has no reference, confirmation or fixed product details. Its TPS still prints present product details and says
  so. It has no quotation list.

## Database changes

V14 adds the approval reference and count, the confirmation, and the table `project.protected_product`.

## Limits

- After a change record exists, the TPS must not be issued again (decision 2). The application does not know about change
  records, so the team follows this by hand.
- Notes and site adaptations are free text. The application does not search them for prices.
