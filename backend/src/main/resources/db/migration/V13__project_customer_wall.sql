-- Build plan step 4 (owner approval 2026-12-28): the customer's own wall. Nothing is filled in. The sizes stored until now
-- are layout sizes, so they are not copied into the wall size; the Consultant enters the wall again.
ALTER TABLE project.project_configuration
    ADD COLUMN wall_purpose      VARCHAR(20),
    ADD COLUMN wall_type         VARCHAR(12),
    -- The Consultant confirmed that the furniture does not block lights or trims at the present sizes.
    ADD COLUMN furniture_checked BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE project.project_layout
    ADD COLUMN wall_width_mm  NUMERIC(12, 3) CHECK (wall_width_mm > 0),
    ADD COLUMN wall_height_mm NUMERIC(12, 3) CHECK (wall_height_mm > 0),
    ADD CONSTRAINT project_wall_complete CHECK (num_nonnulls(wall_width_mm, wall_height_mm) IN (0, 2));

ALTER TABLE project.project_zone
    ADD COLUMN width_mm  NUMERIC(12, 3) CHECK (width_mm > 0),
    ADD COLUMN height_mm NUMERIC(12, 3) CHECK (height_mm > 0),
    ADD CONSTRAINT project_zone_size_complete CHECK (num_nonnulls(width_mm, height_mm) IN (0, 2));

ALTER TABLE project.project_wall_item
    ADD COLUMN included BOOLEAN NOT NULL DEFAULT TRUE,
    ADD CONSTRAINT required_item_included CHECK (included OR NOT required);

-- Colour chosen for a wall panel from those the design offers. The Designer's placement itself is never changed.
CREATE TABLE project.project_colour (
    project_placement_id    BIGINT      PRIMARY KEY REFERENCES project.project_placement (project_placement_id) ON DELETE CASCADE,
    configuration_design_id VARCHAR(20) NOT NULL REFERENCES project.project_configuration (configuration_design_id) ON DELETE CASCADE,
    sku_id                  VARCHAR(60) NOT NULL
);
CREATE INDEX project_colour_project_idx ON project.project_colour (configuration_design_id);
