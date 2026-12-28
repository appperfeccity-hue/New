package com.perfeccity.wallcraft.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.perfeccity.wallcraft.integration.FlowFixtures.ADHESIVE;
import static com.perfeccity.wallcraft.integration.FlowFixtures.OPTION;
import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY;
import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY_ALT;
import static com.perfeccity.wallcraft.integration.FlowFixtures.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * WP-1 (OWN-1, owner instruction 2026-12-07): "Designer authors the placement. Consultant configures the actual
 * customer environment without modifying the Designer-authored placement." A project placement is a read-only copy of
 * the published Designer placement: no route creates, edits, moves or deletes it, and every permitted Consultant
 * operation leaves it, and the Designer source, unchanged. The TPS lists the Designer-authored placements.
 * WP-1 specification §7: B-A1 to B-A4, B-B1, B-C1 to B-C3, B-D1, B-D2, B-E1, B-E2.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfiguration.class)
class ProjectPlacementImmutabilityIntegrationTest {

    private static final String OWNER = "consultant";
    private static final Pattern POSITION = Pattern.compile("\\d+, \\d+");

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;

    /** A published three-Zone design; Z1 and Z3 positioned with notes, Z2 unpositioned with notes. All Primary WAL. */
    private record Design(String designId, long layoutId, long z1, List<JsonNode> zones) {
    }

    // ------------------------------------------------------------------ B-A1, B-A2, B-A3

    @Test
    void noRouteCreatesChangesMovesOrDeletesAProjectPlacement() throws Exception {
        FlowFixtures fx = new FlowFixtures(mvc, json);
        Design d = publishedDesign(fx);
        String id = project(fx, d, true);
        String base = "/api/project/projects/" + id;
        JsonNode positioned = placements(fx.ok(get(base), OWNER, null)).get(0);
        long placementId = positioned.get("placementId").asLong();
        long zoneId = positioned.get("sourceZoneId").asLong();
        JsonNode zone = d.zones().get(0);
        String rows = placementRows(id);
        int count = placementCount(id);

        // B-A1: every body, including the formerly permitted same-profile variant swap within the source Zone.
        List<Map<String, Object>> bodies = new ArrayList<>();
        bodies.add(Map.of("skuId", "WPC-FLAT-P200-GRY"));
        bodies.add(Map.of("skuId", PRIMARY_ALT, "xMm", zone.get("centroidX").decimalValue(),
                "yMm", zone.get("centroidY").decimalValue()));
        bodies.add(Map.of("xMm", zone.get("centroidX").decimalValue().add(BigDecimal.TEN)));
        bodies.add(Map.of("yMm", zone.get("centroidY").decimalValue().add(BigDecimal.TEN)));
        bodies.add(Map.of("notes", "changed by the Consultant"));
        Map<String, Object> nulls = new HashMap<>();
        nulls.put("skuId", null);
        nulls.put("xMm", null);
        nulls.put("yMm", null);
        nulls.put("notes", null);
        bodies.add(nulls);
        bodies.add(Map.of());
        for (Map<String, Object> body : bodies) {
            assertUnavailable(fx.call(put(base + "/placements/" + placementId), OWNER, body), "PUT " + body);
            assertUnavailable(fx.call(patch(base + "/placements/" + placementId), OWNER, body), "PATCH " + body);
        }

        // B-A2: no creation or deletion route.
        Map<String, Object> create = Map.of("skuId", PRIMARY, "classification", "PRIMARY",
                "xMm", zone.get("centroidX").decimalValue(), "yMm", zone.get("centroidY").decimalValue());
        assertUnavailable(fx.call(post(base + "/placements"), OWNER, create), "POST placements");
        assertUnavailable(fx.call(post(base + "/zones/" + zoneId + "/placements"), OWNER, create),
                "POST zone placements");
        assertUnavailable(fx.call(delete(base + "/placements/" + placementId), OWNER, null), "DELETE placement");

        // B-A3: no route accepts null or partial coordinates, or clears a position.
        Map<String, Object> partial = new HashMap<>();
        partial.put("xMm", null);
        partial.put("yMm", zone.get("centroidY").decimalValue());
        for (MockHttpServletRequestBuilder req : List.of(put(base + "/placements/" + placementId + "/position"),
                patch(base + "/placements/" + placementId + "/position"),
                post(base + "/placements/" + placementId + "/position"))) {
            assertUnavailable(fx.call(req, OWNER, partial), "partial position");
            assertUnavailable(fx.call(req, OWNER, nulls), "null position");
        }
        assertUnavailable(fx.call(delete(base + "/placements/" + placementId + "/position"), OWNER, null),
                "clear position");

        assertThat(placementRows(id)).isEqualTo(rows);
        assertThat(placementCount(id)).isEqualTo(count).isEqualTo(3);
    }

    // ------------------------------------------------------------------ B-A4

    @Test
    void projectPlacementTableHasNoRotationOrOrientationColumn() {
        List<String> columns = jdbc.queryForList("SELECT column_name FROM information_schema.columns "
                + "WHERE table_schema = 'project' AND table_name = 'project_placement'", String.class);
        assertThat(columns).noneMatch(c -> Pattern.compile("rotat|orient|angle|heading", Pattern.CASE_INSENSITIVE)
                .matcher(c).find());
        // Exact column set of V4__project_schema.sql:54-67.
        assertThat(columns).containsExactlyInAnyOrder("project_placement_id", "configuration_design_id",
                "source_placement_id", "source_layout_id", "source_zone_id", "design_sku_id", "sku_id",
                "classification", "x_mm", "y_mm", "notes");
    }

    // ------------------------------------------------------------------ B-B1, B-C, B-D, B-E

    @Test
    void permittedConsultantOperationsLeavePlacementsAndTheDesignerSourceUnchanged() throws Exception {
        FlowFixtures fx = new FlowFixtures(mvc, json);
        Design d = publishedDesign(fx);
        String designerSource = designerPlacements(fx, d.designId());
        String id = project(fx, d, false);
        String base = "/api/project/projects/" + id;
        String rows = placementRows(id);
        String api = placements(fx.ok(get(base), OWNER, null)).toString();
        assertThat(placementCount(id)).isEqualTo(3);

        // B-D2: each project placement equals its published source on SKU, classification, x, y and notes.
        JsonNode source = fx.ok(get("/api/design/designs/" + d.designId()), "designer", null);
        Map<Long, JsonNode> sourceById = new HashMap<>();
        for (JsonNode z : source.get("layouts").get(0).get("zones")) {
            for (JsonNode pl : z.get("placements")) {
                sourceById.put(pl.get("placementId").asLong(), pl);
            }
        }
        List<Map<String, Object>> stored = jdbc.queryForList("SELECT * FROM project.project_placement "
                + "WHERE configuration_design_id = ? ORDER BY project_placement_id", id);
        assertThat(stored).hasSize(3);
        for (Map<String, Object> row : stored) {
            JsonNode src = sourceById.get(((Number) row.get("source_placement_id")).longValue());
            assertThat(src).as("source of " + row).isNotNull();
            assertThat(row.get("sku_id")).isEqualTo(src.get("skuId").asText()).isEqualTo(row.get("design_sku_id"));
            assertThat(row.get("classification")).isEqualTo(src.get("classification").asText());
            assertThat(decimal(row.get("x_mm"))).isEqualTo(decimal(src.get("xMm")));
            assertThat(decimal(row.get("y_mm"))).isEqualTo(decimal(src.get("yMm")));
            assertThat(row.get("notes")).isEqualTo(src.get("notes").asText());
            assertThat(((Number) row.get("source_zone_id")).longValue()).isEqualTo(src.get("zoneId").asLong());
            assertThat(((Number) row.get("source_layout_id")).longValue()).isEqualTo(d.layoutId());
        }

        // B-B1: after each permitted operation the stored rows, the API view, the count and the Designer source are
        // unchanged (B-C3, B-D1).
        Step check = step -> {
            assertThat(placementRows(id)).as("rows after " + step).isEqualTo(rows);
            assertThat(placementCount(id)).as("count after " + step).isEqualTo(3);
            assertThat(placements(fx.ok(get(base), OWNER, null)).toString()).as("API after " + step).isEqualTo(api);
            assertThat(designerPlacements(fx, d.designId())).as("Designer source after " + step)
                    .isEqualTo(designerSource);
        };

        // B-C1: actual Layout dimensions remain available and are stored.
        // Step 4: the Consultant enters the wall, and the Layout follows in the published proportion.
        assertUnavailable(fx.call(put(base + "/layouts/" + d.layoutId() + "/dimensions"), OWNER,
                Map.of("actualWidthMm", 3980, "actualHeightMm", 2790)), "typing a Layout size");
        JsonNode publishedWall = fx.ok(get(base), OWNER, null).get("layouts").get(0).get("publishedWall");
        JsonNode publishedLayout = fx.ok(get(base), OWNER, null).get("layouts").get(0);
        JsonNode detail = fx.ok(put(base + "/layouts/" + d.layoutId() + "/wall"), OWNER, Map.of(
                "wallWidthMm", publishedWall.get("widthMm").asDouble() * 3980 / publishedLayout.get("designWidthMm").asDouble(),
                "wallHeightMm", publishedWall.get("heightMm").asDouble() * 2790 / publishedLayout.get("designHeightMm").asDouble()));
        assertThat(detail.get("layouts").get(0).get("actualWidthMm").decimalValue()).isEqualByComparingTo("3980");
        assertThat(detail.get("layouts").get(0).get("actualHeightMm").decimalValue()).isEqualByComparingTo("2790");
        check.after("wall");

        // B-C2: adaptations can be added and removed.
        detail = fx.ok(post(base + "/adaptations"), OWNER,
                Map.of("sourceLayoutId", d.layoutId(), "category", "OBSTRUCTION", "description", "Switchboard"));
        assertThat(detail.get("adaptations")).hasSize(1);
        check.after("add adaptation");
        fx.ok(delete(base + "/adaptations/" + detail.get("adaptations").get(0).get("id").asLong()), OWNER, null);
        assertThat(fx.ok(get(base), OWNER, null).get("adaptations")).isEmpty();
        check.after("remove adaptation");
        fx.ok(post(base + "/adaptations"), OWNER,
                Map.of("sourceLayoutId", d.layoutId(), "category", "OTHER", "description", "Skirting removed"));
        check.after("add adaptation (kept)");

        fx.ok(post(base + "/actual-bom/copy-reference"), OWNER, null);
        check.after("copy reference");

        // Step 4: the panels of the Actual BOM are those on the wall.
        List<Map<String, Object>> lines = List.of(
                line(1, d.layoutId(), null, PRIMARY, "PRIMARY", 78, "PCS", null, true),
                line(2, d.layoutId(), null, OPTION, "OPTION", 2, "PCS", 1, true),
                line(3, d.layoutId(), null, ADHESIVE, null, 7, "TUBE", null, true));
        fx.ok(post(base + "/actual-bom/preview"), OWNER, Map.of("lines", lines));
        check.after("preview");
        detail = fx.ok(put(base + "/actual-bom"), OWNER, Map.of("lines", lines));
        assertThat(detail.get("actualBom").toString()).contains("78");
        check.after("save Actual BOM");
        fx.ok(get(base + "/actual-bom/variance"), OWNER, null);
        check.after("variance");
        fx.ok(post(base + "/actual-bom/validate"), OWNER, null);
        check.after("validate");
        fx.ok(post(base + "/actual-bom/approve"), OWNER, null);
        check.after("approve");
        fx.ok(post(base + "/actual-bom/protect"), OWNER, FlowFixtures.confirmation(
                fx.ok(get(base), OWNER, null).get("approvalReference").asText()));
        check.after("protect");
        String documentId = fx.ok(post(base + "/tps"), OWNER, null).get("documentId").asText();
        check.after("generate TPS");

        // B-E1, B-E2: section 3 lists the Designer-authored SKU, position and notes, not the Actual BOM SKU.
        MvcResult pdf = fx.call(get(base + "/tps/" + documentId + "/content"), OWNER, null);
        assertThat(pdf.getResponse().getStatus()).isEqualTo(200);
        String text = pdfText(pdf.getResponse().getContentAsByteArray()).replaceAll("\\s+", " ");
        // Headings and tables are extracted separately: the placement table runs from its header row to the
        // header row of the Protected Actual BOM table.
        assertThat(text).contains("3. Actual placements", "4. Protected Actual BOM");
        int s3 = text.indexOf("Layout Zone SKU Product Class Finish Position (mm)");
        int s4 = text.indexOf("Line SKU Description Class Quantity Unit");
        assertThat(s3).isNotNegative();
        assertThat(s4).isGreaterThan(s3);
        String placementsSection = text.substring(s3, s4);
        String bomSection = text.substring(s4);
        assertThat(placementsSection).doesNotContain(PRIMARY_ALT);
        assertThat(bomSection).contains(PRIMARY).contains("78");
        // One row per placement, in Zone order: Designer SKU, then the position (empty for Z2), then the notes.
        String sku = Pattern.quote(PRIMARY);
        assertThat(placementsSection).containsPattern("\\S+ Z1 " + sku + " .*?PRIMARY .*?"
                + Pattern.quote(position(d.zones().get(0))) + " ?Designer note Z1 "
                + "\\S+ Z2 " + sku + " .*?PRIMARY [^0-9]*?Designer note Z2 "
                + "\\S+ Z3 " + sku + " .*?PRIMARY .*?" + Pattern.quote(position(d.zones().get(2)))
                + " ?Designer note Z3");
        // The unpositioned Z2 placement has an empty position: exactly two positions are printed.
        Matcher m = POSITION.matcher(placementsSection);
        int positions = 0;
        while (m.find()) {
            positions++;
        }
        assertThat(positions).as(placementsSection).isEqualTo(2);
    }

    @FunctionalInterface
    private interface Step {
        void after(String step) throws Exception;
    }

    // ------------------------------------------------------------------ fixtures

    private Design publishedDesign(FlowFixtures fx) throws Exception {
        JsonNode design = fx.ok(post("/api/design/designs"), "designer",
                Map.of("name", "Immutability wall", "wallType", "STRAIGHT"));
        String designId = design.get("designId").asText();
        long layoutId = design.get("layouts").get(0).get("layoutId").asLong();
        byte[] dxf = new ClassPathResource("straight-wall-3-zones.dxf").getContentAsByteArray();
        JsonNode view = json.readTree(mvc.perform(multipart("/api/design/designs/" + designId + "/layouts/" + layoutId
                        + "/dxf").file(new MockMultipartFile("file", "wall.dxf", "application/dxf", dxf))
                        .with(httpBasic("designer", "designer-pw")))
                .andReturn().getResponse().getContentAsString());
        List<String> dividers = new ArrayList<>();
        view.get("entities").forEach(e -> {
            if ("DIVIDERS".equals(e.get("layer").asText())) {
                dividers.add(e.get("id").asText());
            }
        });
        design = fx.ok(post("/api/design/designs/" + designId + "/layouts/" + layoutId + "/geometry"), "designer",
                Map.of("entityIds", dividers, "originX", 0, "originY", 0, "confirmReset", false));
        List<JsonNode> zones = new ArrayList<>();
        design.get("layouts").get(0).get("zones").forEach(zones::add);
        assertThat(zones).hasSize(3);
        for (int i = 0; i < zones.size(); i++) {
            JsonNode z = zones.get(i);
            Map<String, Object> body = new HashMap<>();
            body.put("skuId", PRIMARY);
            body.put("classification", "PRIMARY");
            body.put("xMm", i == 1 ? null : z.get("centroidX").decimalValue());
            body.put("yMm", i == 1 ? null : z.get("centroidY").decimalValue());
            body.put("notes", "Designer note Z" + (i + 1));
            fx.ok(post("/api/design/designs/" + designId + "/zones/" + z.get("zoneId").asLong() + "/placements"),
                    "designer", body);
        }
        long z1 = zones.get(0).get("zoneId").asLong();
        fx.ok(put("/api/design/designs/" + designId + "/reference-bom"), "designer", Map.of("lines", List.of(
                line(1, layoutId, z1, PRIMARY, "PRIMARY", 24, "PCS", null, false),
                line(2, layoutId, z1, OPTION, "OPTION", 2, "PCS", 1, false),
                line(3, layoutId, null, ADHESIVE, null, 6, "TUBE", null, false))));
        new FlowFixtures(mvc, json).stateFacts(designId);
        fx.ok(post("/api/design/designs/" + designId + "/publish"), "designer", null);
        return new Design(designId, layoutId, z1, zones);
    }

    private static String project(FlowFixtures fx, Design d, boolean copyReferenceBom) throws Exception {
        return fx.ok(post("/api/project/projects"), OWNER, FlowFixtures.projectRequest(
                d.designId(), copyReferenceBom))
                .get("configurationDesignId").asText();
    }

    private static List<JsonNode> placements(JsonNode detail) {
        List<JsonNode> all = new ArrayList<>();
        for (JsonNode l : detail.get("layouts")) {
            for (JsonNode z : l.get("zones")) {
                z.get("placements").forEach(all::add);
            }
        }
        all.sort(java.util.Comparator.comparingLong(p -> p.get("placementId").asLong()));
        return all;
    }

    private static String designerPlacements(FlowFixtures fx, String designId) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (JsonNode l : fx.ok(get("/api/design/designs/" + designId), "designer", null).get("layouts")) {
            for (JsonNode z : l.get("zones")) {
                sb.append(z.get("zoneId")).append(':').append(z.get("placements")).append('\n');
            }
        }
        return sb.toString();
    }

    private String placementRows(String projectId) {
        return jdbc.queryForList("SELECT * FROM project.project_placement WHERE configuration_design_id = ? "
                + "ORDER BY project_placement_id", projectId).toString();
    }

    private int placementCount(String projectId) {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM project.project_placement "
                + "WHERE configuration_design_id = ?", Integer.class, projectId);
        return n == null ? 0 : n;
    }

    private static void assertUnavailable(MvcResult r, String what) throws Exception {
        assertThat(r.getResponse().getStatus()).as(what + ": " + r.getResponse().getContentAsString())
                .isIn(404, 405);
    }

    private static BigDecimal decimal(Object v) {
        if (v == null || (v instanceof JsonNode n && n.isNull())) {
            return null;
        }
        BigDecimal b = v instanceof JsonNode n ? n.decimalValue() : (BigDecimal) v;
        return b.setScale(3, RoundingMode.HALF_UP);
    }

    private static String position(JsonNode zone) {
        return zone.get("centroidX").decimalValue().setScale(0, RoundingMode.HALF_UP).toPlainString() + ", "
                + zone.get("centroidY").decimalValue().setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    private static String pdfText(byte[] pdf) throws Exception {
        PdfReader reader = new PdfReader(pdf);
        try {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i <= reader.getNumberOfPages(); i++) {
                sb.append(extractor.getTextFromPage(i)).append('\n');
            }
            return sb.toString();
        } finally {
            reader.close();
        }
    }
}
