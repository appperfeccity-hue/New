# Step 1: published designs stay fixed

Status: **Merged into the main branch on 2026-12-28 with the owner's approval. Not independently audited.**
Authority: owner approval of build plan step 1 and answers P1 and P2, 2026-12-28. P2 belongs to steps 3 and 4 and is not implemented here.

## Behaviour

| Situation | Before | Now |
|---|---|---|
| Edit a withdrawn (UNPUBLISHED) design | Allowed | Refused, 409 `DESIGN_PUBLISHED` |
| Publish a withdrawn design | New reference (`-P2`) for possibly changed content | Same reference, count and date; content is unchanged |
| Change a design that was published | Unpublish, edit, republish | `POST /api/design/designs/{id}/copy` creates a new draft with its own code |
| Existing project after withdrawal | Could not copy or compare the Reference BOM | Still can |
| New project from a withdrawn design | Refused | Refused |

The project response has a new field, `sourceReferenceBomAvailable`. `sourceStillPublished` keeps its meaning.

## Database change (V7)

Adds `design.design_template.publication_content_verified`. Designs that are already UNPUBLISHED when V7 runs are set to
`FALSE`, because they could have been edited since withdrawal. They cannot be offered again and their Reference BOM is
not served to projects. They can be copied. No other row or column is changed.

## Check for older projects (read-only, run after V7)

Lists every project whose source content was replaced or cannot be verified. It is not possible to recover that content.
Projects keep their own copied layouts, placements and Actual BOM.

```sql
SELECT p.configuration_design_id, p.name, p.actual_bom_state,
       p.source_publication_reference, d.publication_reference AS current_reference, d.status
FROM project.project_configuration p
JOIN design.design_template d ON d.design_id = p.source_design_id
WHERE p.source_publication_reference <> d.publication_reference
   OR NOT d.publication_content_verified
ORDER BY p.configuration_design_id;
```

## Limits

- The lock is enforced in the design service, which every edit goes through. There is no database trigger, so a direct
  SQL change is not blocked.
- Content edited before DP-1 while published (open item DP-DATA) is not detected.
- Specification v1.25 needs no change for this step: BR-51y already makes published Design Templates immutable. Open
  question Q-16 can record that "unpublish" means withdraw, and that a withdrawn design stays locked.
