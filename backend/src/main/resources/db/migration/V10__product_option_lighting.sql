-- Build plan step 3B (owner approval 2026-12-28): Admin records whether an OPTION product is part of a Profile Light, part
-- of a Cove Light, or not a light. NULL = not recorded. Nothing is derived from a name or filled in here.
ALTER TABLE product.sku
    ADD COLUMN option_lighting VARCHAR(12) CHECK (option_lighting IN ('NOT_A_LIGHT', 'PROFILE', 'COVE'));
