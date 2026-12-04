-- Project module — Project Truth (Consultant authority): Project Configuration, actual dimensions, finishes and
-- variants, site adaptations, actual placement, Actual BOM and the Project-to-TPS association.
-- Source design and TPS documents are referenced by identifier only; no foreign key leaves this schema.
CREATE SCHEMA IF NOT EXISTS project;

CREATE SEQUENCE project.configuration_id_seq START 1;

CREATE TABLE project.project_configuration (
    configuration_design_id      VARCHAR(20)  PRIMARY KEY,
    name                         VARCHAR(200) NOT NULL,
    site_name                    VARCHAR(200),
    site_address                 TEXT,
    source_design_id             VARCHAR(20)  NOT NULL,
    source_publication_reference VARCHAR(40)  NOT NULL,
    source_design_name           VARCHAR(200) NOT NULL,
    actual_bom_state             VARCHAR(12)  NOT NULL CHECK (actual_bom_state IN ('PREPARED', 'VALIDATED', 'APPROVED', 'PROTECTED')),
    validated_at                 TIMESTAMPTZ,
    approved_by                  VARCHAR(64),
    approved_at                  TIMESTAMPTZ,
    protection_reference         VARCHAR(60),
    protected_by                 VARCHAR(64),
    protected_at                 TIMESTAMPTZ,
    created_by                   VARCHAR(64),
    created_at                   TIMESTAMPTZ  NOT NULL,
    updated_at                   TIMESTAMPTZ  NOT NULL
);

CREATE TABLE project.project_layout (
    project_layout_id       BIGSERIAL     PRIMARY KEY,
    configuration_design_id VARCHAR(20)   NOT NULL REFERENCES project.project_configuration (configuration_design_id) ON DELETE CASCADE,
    source_layout_id        BIGINT        NOT NULL,
    label                   VARCHAR(4)    NOT NULL,
    design_width_mm         NUMERIC(12, 3) NOT NULL,
    design_height_mm        NUMERIC(12, 3) NOT NULL,
    actual_width_mm         NUMERIC(12, 3) NOT NULL CHECK (actual_width_mm > 0),
    actual_height_mm        NUMERIC(12, 3) NOT NULL CHECK (actual_height_mm > 0),
    UNIQUE (configuration_design_id, source_layout_id)
);

-- Snapshot of the source zone geometry needed for actual placement and visualization (read from the published
-- Design API; the Design Template itself is never modified).
CREATE TABLE project.project_zone (
    project_zone_id         BIGSERIAL     PRIMARY KEY,
    configuration_design_id VARCHAR(20)   NOT NULL REFERENCES project.project_configuration (configuration_design_id) ON DELETE CASCADE,
    source_layout_id        BIGINT        NOT NULL,
    source_zone_id          BIGINT        NOT NULL,
    label                   VARCHAR(8)    NOT NULL,
    area_mm2                NUMERIC(20, 3) NOT NULL,
    polygon                 JSONB         NOT NULL,
    UNIQUE (configuration_design_id, source_zone_id)
);

-- Actual placement with the selected finish / variant SKU (BR-50).
CREATE TABLE project.project_placement (
    project_placement_id    BIGSERIAL     PRIMARY KEY,
    configuration_design_id VARCHAR(20)   NOT NULL REFERENCES project.project_configuration (configuration_design_id) ON DELETE CASCADE,
    source_placement_id     BIGINT        NOT NULL,
    source_layout_id        BIGINT        NOT NULL,
    source_zone_id          BIGINT        NOT NULL,
    design_sku_id           VARCHAR(60)   NOT NULL,
    sku_id                  VARCHAR(60)   NOT NULL,
    classification          VARCHAR(10)   NOT NULL CHECK (classification IN ('PRIMARY', 'OPTION', 'ADD_ON')),
    x_mm                    NUMERIC(12, 3),
    y_mm                    NUMERIC(12, 3),
    notes                   TEXT,
    UNIQUE (configuration_design_id, source_placement_id)
);

CREATE TABLE project.site_adaptation (
    adaptation_id           BIGSERIAL    PRIMARY KEY,
    configuration_design_id VARCHAR(20)  NOT NULL REFERENCES project.project_configuration (configuration_design_id) ON DELETE CASCADE,
    source_layout_id        BIGINT,
    category                VARCHAR(30)  NOT NULL,
    description             TEXT         NOT NULL,
    created_at              TIMESTAMPTZ  NOT NULL
);

-- Consultant-owned Actual BOM (§6.5). Lifecycle PREPARE → VALIDATE → APPROVE → PROTECT on project_configuration.
CREATE TABLE project.actual_bom_line (
    line_id                 BIGSERIAL     PRIMARY KEY,
    configuration_design_id VARCHAR(20)   NOT NULL REFERENCES project.project_configuration (configuration_design_id) ON DELETE CASCADE,
    line_no                 INTEGER       NOT NULL,
    source_layout_id        BIGINT,
    source_zone_id          BIGINT,
    sku_id                  VARCHAR(60)   NOT NULL,
    classification          VARCHAR(10)   CHECK (classification IN ('PRIMARY', 'OPTION', 'ADD_ON')),
    quantity                NUMERIC(14, 3) NOT NULL CHECK (quantity > 0),
    unit                    VARCHAR(12)   NOT NULL,
    primary_anchor_line_no  INTEGER,
    notes                   TEXT,
    UNIQUE (configuration_design_id, line_no)
);

-- Business relationship between a project and its generated TPS documents (DR-16). Artifact metadata stays in tps.
CREATE TABLE project.project_tps_document (
    tps_document_id         VARCHAR(30)  PRIMARY KEY,
    configuration_design_id VARCHAR(20)  NOT NULL REFERENCES project.project_configuration (configuration_design_id),
    protection_reference    VARCHAR(60)  NOT NULL,
    requested_by            VARCHAR(64),
    requested_at            TIMESTAMPTZ  NOT NULL
);
