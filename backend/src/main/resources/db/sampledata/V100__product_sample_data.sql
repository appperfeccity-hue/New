-- Development sample data for Product Truth (loaded only by the "dev" profile). Contains no prices.
-- The OPTION sheets use the owner-named SKU identities ST-PVC-BASE-10 and ST-PVC-BACK-05 (BR-94, C-05).
-- Other SKUs are illustrative only and are not Product Truth.
INSERT INTO product.product_family (code, name, description) VALUES
 ('WPC', 'WPC Wall Panel', 'Wood-plastic composite decorative wall panels'),
 ('ST', 'ST', 'Family code from the owner-named SKUs ST-PVC-BASE-10 / ST-PVC-BACK-05 (BR-94)'),
 ('LIT', 'Lighting', 'Profile lighting kits'),
 ('FUR', 'Wall Furniture', 'Wall-mounted furniture'),
 ('ACC', 'Accessories', 'Connectors, trims and installation products');

INSERT INTO product.product_category (code, name, description) VALUES
 ('FLUTED', 'Fluted panel', NULL), ('FLAT', 'Flat panel', NULL), ('PVC', 'PVC', NULL),
 ('PLIGHT', 'Profile light', NULL), ('SHELF', 'Shelf', NULL), ('CONN', 'Connector', NULL),
 ('TRIM', 'Trim', NULL), ('ADH', 'Adhesive', NULL);

INSERT INTO product.product_profile (code, name, description) VALUES
 ('P160', '160 mm module', NULL), ('P200', '200 mm module', NULL), ('BASE', 'BASE', NULL), ('BACK', 'BACK', NULL),
 ('L01', 'Linear light L01', NULL), ('S600', '600 mm shelf', NULL), ('C10', 'Clip C10', NULL),
 ('T10', 'End trim T10', NULL), ('A01', 'Adhesive A01', NULL);

INSERT INTO product.product_variant (code, name, description) VALUES
 ('WAL', 'Walnut', NULL), ('OAK', 'Oak', NULL), ('WHT', 'White', NULL), ('GRY', 'Grey', NULL),
 ('BLK', 'Black', NULL), ('STD', 'Standard', NULL),
 ('10', '10', NULL), ('05', '05', NULL);

INSERT INTO product.sku (sku_id, family_code, category_code, profile_code, variant_code, name, description, status,
                         width_mm, height_mm, thickness_mm, coverage_sqm, unit_of_measure, finish_code, colour_name,
                         colour_hex, material, installation_product, technical_specifications, created_at, updated_at) VALUES
 ('WPC-FLUTED-P160-WAL', 'WPC', 'FLUTED', 'P160', 'WAL', 'Fluted WPC panel 160 — Walnut', 'Primary fluted wall panel', 'ACTIVE', 160, 2800, 22, 0.448, 'PCS', 'MATT', 'Walnut', '#5C4033', 'WPC', FALSE, '{"FIRE_RATING":"B-s2,d0","MOISTURE_RESISTANCE":"High","INSTALLATION_METHOD":"Clip and adhesive"}', now(), now()),
 ('WPC-FLUTED-P160-OAK', 'WPC', 'FLUTED', 'P160', 'OAK', 'Fluted WPC panel 160 — Oak', 'Primary fluted wall panel', 'ACTIVE', 160, 2800, 22, 0.448, 'PCS', 'MATT', 'Oak', '#C8A165', 'WPC', FALSE, '{"FIRE_RATING":"B-s2,d0","MOISTURE_RESISTANCE":"High","INSTALLATION_METHOD":"Clip and adhesive"}', now(), now()),
 ('WPC-FLUTED-P160-WHT', 'WPC', 'FLUTED', 'P160', 'WHT', 'Fluted WPC panel 160 — White', 'Primary fluted wall panel', 'ACTIVE', 160, 2800, 22, 0.448, 'PCS', 'SATIN', 'White', '#F2F0EB', 'WPC', FALSE, '{"FIRE_RATING":"B-s2,d0","MOISTURE_RESISTANCE":"High","INSTALLATION_METHOD":"Clip and adhesive"}', now(), now()),
 ('WPC-FLAT-P200-GRY', 'WPC', 'FLAT', 'P200', 'GRY', 'Flat WPC panel 200 — Grey', 'Primary flat wall panel', 'ACTIVE', 200, 2800, 12, 0.56, 'PCS', 'MATT', 'Grey', '#8A8D91', 'WPC', FALSE, '{"FIRE_RATING":"B-s2,d0","INSTALLATION_METHOD":"Clip and adhesive"}', now(), now()),
 ('WPC-FLAT-P200-WHT', 'WPC', 'FLAT', 'P200', 'WHT', 'Flat WPC panel 200 — White', 'Primary flat wall panel', 'ACTIVE', 200, 2800, 12, 0.56, 'PCS', 'MATT', 'White', '#F4F4F2', 'WPC', FALSE, '{"FIRE_RATING":"B-s2,d0","INSTALLATION_METHOD":"Clip and adhesive"}', now(), now()),
 ('ST-PVC-BASE-10', 'ST', 'PVC', 'BASE', '10', 'PVC base sheet ST-PVC-BASE-10', 'Base sheet / batten board', 'ACTIVE', 1220, 2440, 10, 2.9768, 'SHEET', NULL, 'Natural', '#E8E4D8', 'PVC', FALSE, '{"MOISTURE_RESISTANCE":"High","INSTALLATION_METHOD":"Screw fixed"}', now(), now()),
 ('ST-PVC-BACK-05', 'ST', 'PVC', 'BACK', '05', 'PVC back sheet ST-PVC-BACK-05', 'Profile-light back sheet', 'ACTIVE', 1220, 2440, 5, 2.9768, 'SHEET', NULL, 'Black', '#1E1E1E', 'PVC', FALSE, '{"INSTALLATION_METHOD":"Adhesive"}', now(), now()),
 ('LIT-PLIGHT-L01-STD', 'LIT', 'PLIGHT', 'L01', 'STD', 'Profile light kit L01', 'Linear LED profile kit', 'ACTIVE', 20, 2800, 12, NULL, 'SET', NULL, 'Warm white', '#FFE7B0', 'Aluminium / LED', FALSE, '{"INSTALLATION_METHOD":"Recessed in profile"}', now(), now()),
 ('FUR-SHELF-S600-WAL', 'FUR', 'SHELF', 'S600', 'WAL', 'Floating shelf 600 — Walnut', 'Wall-mounted shelf', 'ACTIVE', 600, 40, 250, NULL, 'PCS', 'MATT', 'Walnut', '#5C4033', 'WPC', FALSE, '{"WEIGHT_KG_PER_UNIT":"3.2","INSTALLATION_METHOD":"Concealed bracket"}', now(), now()),
 ('ACC-CONN-C10-STD', 'ACC', 'CONN', 'C10', 'STD', 'Panel clip C10', 'Connector — child item of a Primary panel', 'ACTIVE', NULL, NULL, NULL, NULL, 'PCS', NULL, NULL, NULL, 'Steel', FALSE, '{"INSTALLATION_METHOD":"Screw fixed"}', now(), now()),
 ('ACC-TRIM-T10-BLK', 'ACC', 'TRIM', 'T10', 'BLK', 'End trim T10 — Black', 'Trim — child item of a Primary panel', 'ACTIVE', 10, 2800, 12, NULL, 'RM', NULL, 'Black', '#1E1E1E', 'Aluminium', FALSE, '{"INSTALLATION_METHOD":"Adhesive"}', now(), now()),
 ('ACC-ADH-A01-STD', 'ACC', 'ADH', 'A01', 'STD', 'Panel adhesive A01', 'Installation Product (cross-cutting, not a BOM class)', 'ACTIVE', NULL, NULL, NULL, NULL, 'TUBE', NULL, NULL, NULL, 'MS polymer', TRUE, '{"INSTALLATION_METHOD":"Bead application"}', now(), now());

INSERT INTO product.sku_permitted_classification (sku_id, classification) VALUES
 ('WPC-FLUTED-P160-WAL', 'PRIMARY'), ('WPC-FLUTED-P160-OAK', 'PRIMARY'), ('WPC-FLUTED-P160-WHT', 'PRIMARY'),
 ('WPC-FLAT-P200-GRY', 'PRIMARY'), ('WPC-FLAT-P200-WHT', 'PRIMARY'),
 ('ST-PVC-BASE-10', 'OPTION'), ('ST-PVC-BACK-05', 'OPTION'),
 ('LIT-PLIGHT-L01-STD', 'OPTION'),
 ('FUR-SHELF-S600-WAL', 'ADD_ON'),
 ('ACC-CONN-C10-STD', 'PRIMARY'), ('ACC-TRIM-T10-BLK', 'PRIMARY');
