-- Build plan step 3A (owner approval 2026-12-28): the facts a published design states (contract 2).
-- Nothing is filled in here. Designs published earlier lack these facts and stay locked; the Designer copies them.
ALTER TABLE design.design_template
    ADD COLUMN wall_purpose  VARCHAR(20) CHECK (wall_purpose IN ('TV_UNIT', 'LIVING_ROOM', 'BED_BACK', 'HOME_ENTRANCE', 'MANDIR_CORNER', 'STUDY', 'PHOTO', 'BATHROOM', 'DINING', 'VANITY_CORNER', 'KIDS_ROOM', 'CUSTOM')),
    ADD COLUMN room          VARCHAR(20) CHECK (room IN ('LIVING_ROOM', 'BEDROOM', 'DINING_ROOM', 'OFFICE', 'BATHROOM', 'HOME_ENTRANCE', 'KIDS_ROOM')),
    ADD COLUMN lighting_type VARCHAR(10) CHECK (lighting_type IN ('NONE', 'PROFILE', 'COVE'));

-- The wall the Layout was drawn for, and the Layout's bottom-left corner on that wall (P2).
ALTER TABLE design.layout
    ADD COLUMN wall_width_mm  NUMERIC(12, 3) CHECK (wall_width_mm > 0),
    ADD COLUMN wall_height_mm NUMERIC(12, 3) CHECK (wall_height_mm > 0),
    ADD COLUMN wall_x_mm      NUMERIC(12, 3) CHECK (wall_x_mm >= 0),
    ADD COLUMN wall_y_mm      NUMERIC(12, 3) CHECK (wall_y_mm >= 0),
    ADD CONSTRAINT layout_wall_complete CHECK (num_nonnulls(wall_width_mm, wall_height_mm, wall_x_mm, wall_y_mm) IN (0, 4));

-- Limits within which a project may resize a rectangular Zone (C2).
ALTER TABLE design.zone
    ADD COLUMN min_width_mm  NUMERIC(12, 3) CHECK (min_width_mm > 0),
    ADD COLUMN max_width_mm  NUMERIC(12, 3),
    ADD COLUMN min_height_mm NUMERIC(12, 3) CHECK (min_height_mm > 0),
    ADD COLUMN max_height_mm NUMERIC(12, 3),
    ADD CONSTRAINT zone_limits_complete
        CHECK (num_nonnulls(min_width_mm, max_width_mm, min_height_mm, max_height_mm) IN (0, 4)),
    ADD CONSTRAINT zone_limits_ordered CHECK (min_width_mm <= max_width_mm AND min_height_mm <= max_height_mm);

-- Further colours of the placed wall panel that a project may choose. The placed colour itself is always available.
CREATE TABLE design.placement_colour (
    placement_id BIGINT      NOT NULL REFERENCES design.placement (placement_id) ON DELETE CASCADE,
    sku_id       VARCHAR(60) NOT NULL,
    PRIMARY KEY (placement_id, sku_id)
);
