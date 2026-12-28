-- Build plan step 5 (owner approval 2026-12-28): quotation list and fixed TPS.
ALTER TABLE project.project_configuration
    ADD COLUMN approval_reference VARCHAR(40),
    ADD COLUMN approval_count     INTEGER NOT NULL DEFAULT 0 CHECK (approval_count >= 0),
    -- Statement of the person who protected the BOM: the customer accepted the quotation and payment was verified.
    -- No payment is stored. Null for projects protected before this was asked.
    ADD COLUMN acceptance_and_payment_confirmed BOOLEAN;

-- A BOM approved before this step gets a reference, so that it can be quoted without a new approval.
UPDATE project.project_configuration
SET approval_count = 1, approval_reference = 'APPR-' || configuration_design_id || '-1'
WHERE actual_bom_state = 'APPROVED';

CREATE UNIQUE INDEX project_approval_reference_uq ON project.project_configuration (approval_reference);

-- Product details as they were when the Actual BOM was protected. Projects protected earlier have no rows here.
CREATE TABLE project.protected_product (
    protected_product_id     BIGSERIAL    PRIMARY KEY,
    configuration_design_id  VARCHAR(20)  NOT NULL REFERENCES project.project_configuration (configuration_design_id),
    sku_id                   VARCHAR(60)  NOT NULL,
    name                     TEXT         NOT NULL,
    width_mm                 NUMERIC,
    height_mm                NUMERIC,
    thickness_mm             NUMERIC,
    material                 TEXT,
    colour_name              TEXT,
    finish_code              TEXT,
    technical_specifications JSONB        NOT NULL,
    UNIQUE (configuration_design_id, sku_id)
);
