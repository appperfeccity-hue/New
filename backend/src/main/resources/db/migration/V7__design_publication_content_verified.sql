-- Build plan step 1 (owner approval 2026-12-28): the content behind a publication reference never changes.
-- Until now a design could be edited while UNPUBLISHED, so the content of a design that is UNPUBLISHED at this point
-- cannot be proven to match its last publication reference. Such rows are marked, not changed: they are not offered
-- again and their Reference BOM is not served as that publication. "Copy as new design" remains available.
ALTER TABLE design.design_template
    ADD COLUMN publication_content_verified BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE design.design_template SET publication_content_verified = FALSE WHERE status = 'UNPUBLISHED';
