-- Step 2 report on existing records (owner decision 2026-12-28, MIG-02: report only). Read-only: it changes nothing.
-- Run it after Admin has assigned Product Roles; until then the first two sections list what is still to be assigned.
WITH design_line AS (
    SELECT 'Published design'::text AS record, d.design_id AS record_id, d.status::text AS state, l.line_no,
           l.layout_id, l.zone_id, l.sku_id, l.classification, l.primary_anchor_line_no
    FROM design.reference_bom_line l JOIN design.design_template d USING (design_id)
    WHERE d.status <> 'DRAFT'
), project_line AS (
    SELECT 'Project BOM'::text, p.configuration_design_id, p.actual_bom_state::text, l.line_no,
           l.source_layout_id, l.source_zone_id, l.sku_id, l.classification, l.primary_anchor_line_no
    FROM project.actual_bom_line l JOIN project.project_configuration p USING (configuration_design_id)
), line AS (
    SELECT b.*, s.primary_role FROM (SELECT * FROM design_line UNION ALL SELECT * FROM project_line) b
    LEFT JOIN product.sku s USING (sku_id)
), placed AS (
    SELECT d.design_id, d.status::text AS state, y.layout_id, z.zone_id, z.label AS zone, y.label AS layout,
           p.sku_id, s.primary_role
    FROM design.design_template d
    JOIN design.layout y USING (design_id)
    JOIN design.zone z USING (layout_id)
    LEFT JOIN design.placement p ON p.zone_id = z.zone_id AND p.classification = 'PRIMARY'
    LEFT JOIN product.sku s ON s.sku_id = p.sku_id
    WHERE d.status <> 'DRAFT'
)
SELECT '1 Product without a role' AS finding, 'Product' AS record, c.sku_id AS record_id, s.status::text AS state,
       'Permitted as PRIMARY' AS detail
FROM product.sku_permitted_classification c JOIN product.sku s USING (sku_id)
WHERE c.classification = 'PRIMARY' AND s.primary_role IS NULL AND s.status <> 'RETIRED'
UNION ALL
SELECT '2 PRIMARY line without a role', record, record_id, state, 'Line ' || line_no || ': ' || sku_id
FROM line WHERE classification = 'PRIMARY' AND primary_role IS NULL
UNION ALL
SELECT '3 Zone without exactly one panel placement', 'Published design', design_id, state,
       'Zone ' || layout || '/' || zone || ': ' || count(*) FILTER (WHERE primary_role = 'PANEL') || ' panels'
FROM placed GROUP BY design_id, state, layout_id, layout, zone_id, zone
HAVING count(*) FILTER (WHERE primary_role = 'PANEL') <> 1
UNION ALL
SELECT '4 More than one panel line in a zone', record, record_id, state, 'Zone id ' || zone_id || ': ' || count(*) || ' lines'
FROM line WHERE classification = 'PRIMARY' AND primary_role = 'PANEL' AND zone_id IS NOT NULL
GROUP BY record, record_id, state, zone_id HAVING count(*) > 1
UNION ALL
SELECT '5 More than three panel products in a layout', record, record_id, state,
       'Layout id ' || layout_id || ': ' || count(DISTINCT sku_id)
FROM line WHERE classification = 'PRIMARY' AND primary_role = 'PANEL' AND layout_id IS NOT NULL
GROUP BY record, record_id, state, layout_id HAVING count(DISTINCT sku_id) > 3
UNION ALL
SELECT '6 Panel line attached to another line', record, record_id, state, 'Line ' || line_no || ': ' || sku_id
FROM line WHERE classification = 'PRIMARY' AND primary_role = 'PANEL' AND primary_anchor_line_no IS NOT NULL
UNION ALL
SELECT '7 Trim, connector or OPTION not attached correctly', l.record, l.record_id, l.state,
       'Line ' || l.line_no || ': ' || l.sku_id
FROM line l LEFT JOIN line o ON o.record = l.record AND o.record_id = l.record_id
                            AND o.line_no = l.primary_anchor_line_no
WHERE ((l.classification = 'PRIMARY' AND l.primary_role = 'SUPPORTING_PRODUCT') OR l.classification = 'OPTION')
  AND NOT coalesce(o.classification = 'PRIMARY' AND o.primary_role = 'PANEL'
                   AND o.layout_id IS NOT DISTINCT FROM l.layout_id
                   AND (l.classification = 'OPTION' OR o.zone_id = l.zone_id), FALSE)
UNION ALL
SELECT DISTINCT '8 Add-on without a clearance statement', l.record, l.record_id, l.state, l.sku_id
FROM line l JOIN product.sku s USING (sku_id) WHERE l.classification = 'ADD_ON' AND s.clearance_required IS NULL
ORDER BY 1, 2, 3, 5;
