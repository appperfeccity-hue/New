-- Build plan step 3B, BR-30 as approved 2026-12-28: furniture and decor lights (ADD-ON) are placed on the wall, outside
-- zones. Existing placements are not changed; a design that still has an ADD-ON in a zone cannot be published.
CREATE TABLE design.wall_item (
    wall_item_id      BIGSERIAL      PRIMARY KEY,
    layout_id         BIGINT         NOT NULL REFERENCES design.layout (layout_id) ON DELETE CASCADE,
    sku_id            VARCHAR(60)    NOT NULL,
    -- Bottom-left corner of the product, measured from the bottom-left corner of the wall.
    x_mm              NUMERIC(12, 3) NOT NULL CHECK (x_mm >= 0),
    y_mm              NUMERIC(12, 3) NOT NULL CHECK (y_mm >= 0),
    -- TRUE = required, FALSE = the Consultant may leave it out. Always stated by the Designer.
    required          BOOLEAN        NOT NULL,
    -- The Designer checked that it does not block the installation, access or use of lights and trims.
    clear_of_fittings BOOLEAN        NOT NULL DEFAULT FALSE,
    notes             TEXT
);
CREATE INDEX wall_item_layout_idx ON design.wall_item (layout_id);
