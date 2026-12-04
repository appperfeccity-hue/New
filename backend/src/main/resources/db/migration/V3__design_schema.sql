-- Design module — Design Truth (Designer authority): Design Templates, Layouts, Zones, Placements, Reference BOM.
-- SKU references are plain skuId values; no foreign key crosses into the product schema (DR-32, DR-33).
CREATE SCHEMA IF NOT EXISTS design;

CREATE SEQUENCE design.design_id_seq START 1;

CREATE TABLE design.design_template (
    design_id             VARCHAR(20)  PRIMARY KEY,
    name                  VARCHAR(200) NOT NULL,
    description           TEXT,
    wall_type             VARCHAR(12)  NOT NULL CHECK (wall_type IN ('STRAIGHT', 'L_CORNER')),
    status                VARCHAR(12)  NOT NULL CHECK (status IN ('DRAFT', 'PUBLISHED', 'UNPUBLISHED')),
    publication_reference VARCHAR(40),
    publication_count     INTEGER      NOT NULL DEFAULT 0,
    published_at          TIMESTAMPTZ,
    created_by            VARCHAR(64),
    created_at            TIMESTAMPTZ  NOT NULL,
    updated_at            TIMESTAMPTZ  NOT NULL
);

-- One rectangular Layout per wall face: STRAIGHT = 1 (A), L_CORNER = 2 (A, B) (GR-05, GR-06).
CREATE TABLE design.layout (
    layout_id            BIGSERIAL    PRIMARY KEY,
    design_id            VARCHAR(20)  NOT NULL REFERENCES design.design_template (design_id) ON DELETE CASCADE,
    label                VARCHAR(4)   NOT NULL,
    position             INTEGER      NOT NULL,
    width_mm             NUMERIC(12, 3) NOT NULL CHECK (width_mm > 0),
    height_mm            NUMERIC(12, 3) NOT NULL CHECK (height_mm > 0),
    dxf_storage_key      VARCHAR(300),
    dxf_file_name        VARCHAR(200),
    geometry_status      VARCHAR(12)  NOT NULL CHECK (geometry_status IN ('NONE', 'VALIDATED')),
    geometry_fingerprint VARCHAR(64),
    geometry_input       JSONB,
    geometry_stats       JSONB,
    geometry_warnings    JSONB,
    geometry_processed_at TIMESTAMPTZ,
    UNIQUE (design_id, label)
);

-- Business Zones: one per bounded DCEL Face (GR-09, GR-13, GR-14); 1–5 per Layout (GR-07, GR-08).
CREATE TABLE design.zone (
    zone_id      BIGSERIAL     PRIMARY KEY,
    layout_id    BIGINT        NOT NULL REFERENCES design.layout (layout_id) ON DELETE CASCADE,
    face_index   INTEGER       NOT NULL,
    label        VARCHAR(8)    NOT NULL,
    area_mm2     NUMERIC(20, 3) NOT NULL CHECK (area_mm2 > 0),
    centroid_x   NUMERIC(12, 3) NOT NULL,
    centroid_y   NUMERIC(12, 3) NOT NULL,
    polygon      JSONB         NOT NULL,
    adjacent_faces JSONB       NOT NULL,
    UNIQUE (layout_id, face_index),
    UNIQUE (layout_id, label)
);

-- Placement belongs to Zone, not directly to Layout (BR-30) and references one SKU (BR-34).
CREATE TABLE design.placement (
    placement_id   BIGSERIAL     PRIMARY KEY,
    zone_id        BIGINT        NOT NULL REFERENCES design.zone (zone_id) ON DELETE CASCADE,
    sku_id         VARCHAR(60)   NOT NULL,
    classification VARCHAR(10)   NOT NULL CHECK (classification IN ('PRIMARY', 'OPTION', 'ADD_ON')),
    x_mm           NUMERIC(12, 3),
    y_mm           NUMERIC(12, 3),
    notes          TEXT
);

-- Designer-owned, manually authored Reference BOM (§5.4). Quantities are explicit inputs.
CREATE TABLE design.reference_bom_line (
    line_id                BIGSERIAL     PRIMARY KEY,
    design_id              VARCHAR(20)   NOT NULL REFERENCES design.design_template (design_id) ON DELETE CASCADE,
    line_no                INTEGER       NOT NULL,
    layout_id              BIGINT        REFERENCES design.layout (layout_id) ON DELETE CASCADE,
    zone_id                BIGINT        REFERENCES design.zone (zone_id) ON DELETE CASCADE,
    sku_id                 VARCHAR(60)   NOT NULL,
    classification         VARCHAR(10)   CHECK (classification IN ('PRIMARY', 'OPTION', 'ADD_ON')),
    quantity               NUMERIC(14, 3) NOT NULL CHECK (quantity > 0),
    unit                   VARCHAR(12)   NOT NULL,
    primary_anchor_line_no INTEGER,
    notes                  TEXT,
    UNIQUE (design_id, line_no)
);
