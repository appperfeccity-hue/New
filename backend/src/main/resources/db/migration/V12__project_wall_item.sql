-- Build plan step 3B: read-only project copy of the Designer's furniture and decor lights on the wall.
CREATE TABLE project.project_wall_item (
    project_wall_item_id    BIGSERIAL      PRIMARY KEY,
    configuration_design_id VARCHAR(20)    NOT NULL REFERENCES project.project_configuration (configuration_design_id) ON DELETE CASCADE,
    source_wall_item_id     BIGINT         NOT NULL,
    source_layout_id        BIGINT         NOT NULL,
    sku_id                  VARCHAR(60)    NOT NULL,
    x_mm                    NUMERIC(12, 3) NOT NULL,
    y_mm                    NUMERIC(12, 3) NOT NULL,
    required                BOOLEAN        NOT NULL,
    notes                   TEXT,
    UNIQUE (configuration_design_id, source_wall_item_id)
);
