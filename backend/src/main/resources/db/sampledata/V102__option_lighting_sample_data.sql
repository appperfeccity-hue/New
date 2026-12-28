-- Development sample data only: lighting statement of the sample OPTION products.
UPDATE product.sku SET option_lighting = 'PROFILE' WHERE sku_id = 'LIT-PLIGHT-L01-STD';
UPDATE product.sku SET option_lighting = 'NOT_A_LIGHT' WHERE sku_id IN ('ST-PVC-BASE-10', 'ST-PVC-BACK-05');
