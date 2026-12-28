-- Development sample data only. Roles follow OD-C12 decision 6 / G2 amendment section 9.1, listed SKU by SKU.
UPDATE product.sku SET primary_role = 'PANEL' WHERE sku_id IN
 ('WPC-FLUTED-P160-WAL', 'WPC-FLUTED-P160-OAK', 'WPC-FLUTED-P160-WHT', 'WPC-FLAT-P200-GRY', 'WPC-FLAT-P200-WHT');
UPDATE product.sku SET primary_role = 'SUPPORTING_PRODUCT' WHERE sku_id IN ('ACC-CONN-C10-STD', 'ACC-TRIM-T10-BLK');
UPDATE product.sku SET colour_of_sku_id = 'WPC-FLUTED-P160-WAL' WHERE sku_id IN
 ('WPC-FLUTED-P160-OAK', 'WPC-FLUTED-P160-WHT');
UPDATE product.sku SET colour_of_sku_id = 'WPC-FLAT-P200-GRY' WHERE sku_id = 'WPC-FLAT-P200-WHT';
UPDATE product.sku SET clearance_required = FALSE WHERE sku_id = 'FUR-SHELF-S600-WAL';
