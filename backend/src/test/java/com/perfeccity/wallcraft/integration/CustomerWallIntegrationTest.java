package com.perfeccity.wallcraft.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY;
import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY_ALT;
import static com.perfeccity.wallcraft.integration.FlowFixtures.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/** Build plan step 4: the customer's own wall and the check before BOM approval (contract 3). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfiguration.class)
class CustomerWallIntegrationTest {

    private static final String SHELF = "FUR-SHELF-S600-WAL";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;

    private FlowFixtures fx;
    private FlowFixtures.Published design;
    private String project;

    /** A published design with an optional and a required shelf and an offered colour, and a project from it. */
    @BeforeEach
    void setUp() throws Exception {
        fx = new FlowFixtures(mvc, json);
        design = fx.publishableDraft();
        String base = "/api/design/designs/" + design.designId();
        JsonNode d = fx.ok(get(base), "designer", null);
        long panel = d.get("layouts").get(0).get("zones").get(0).get("placements").get(0).get("placementId").asLong();
        fx.ok(put(base + "/placements/" + panel + "/colours"), "designer", Map.of("skuIds", List.of(PRIMARY_ALT)));
        for (Map<String, Object> item : List.of(shelf(200, true), shelf(3500, false))) {
            fx.ok(post(base + "/layouts/" + design.layoutId() + "/wall-items"), "designer", item);
        }
        List<Map<String, Object>> lines = new ArrayList<>(FlowFixtures.otherPanels(design, false));
        lines.add(line(1, design.layoutId(), design.firstZoneId(), PRIMARY, "PRIMARY", 24, "PCS", null, false));
        lines.add(line(2, design.layoutId(), null, SHELF, "ADD_ON", 2, "PCS", null, false));
        fx.ok(put(base + "/reference-bom"), "designer", Map.of("lines", lines));
        fx.ok(post(base + "/publish"), "designer", null);
        project = "/api/project/projects/" + fx.preparedProject("consultant", design);
    }

    // ------------------------------------------------------------------ which design fits the wall

    @Test
    void aDesignForAnotherWallCannotBeUsed() throws Exception {
        for (Map<String, String> other : List.of(Map.of("wallPurpose", "STUDY"), Map.of("wallType", "L_CORNER"))) {
            Map<String, Object> request = new HashMap<>(FlowFixtures.projectRequest(design.designId(), true));
            request.putAll(other);
            rejected(fx.call(post("/api/project/projects"), "consultant", request), "DESIGN_DOES_NOT_FIT_WALL", "not ");
        }
        Map<String, Object> silent = new HashMap<>(FlowFixtures.projectRequest(design.designId(), true));
        silent.remove("wallPurpose");
        rejected(fx.call(post("/api/project/projects"), "consultant", silent), "DESIGN_DOES_NOT_FIT_WALL", "State the purpose");
    }

    // ------------------------------------------------------------------ wall and zones

    @Test
    void thePublishedWallPassesAndCanBeApproved() throws Exception {
        assertThat(project().get("findings")).isEmpty();
        approve();
    }

    @Test
    void theLayoutFollowsTheWallInProportionAndIsNeverTyped() throws Exception {
        JsonNode before = layout();
        JsonNode l = enterWall(1.05, 0.98).get("layouts").get(0);
        assertThat(l.get("actualWidthMm").asDouble()).isEqualTo(before.get("designWidthMm").asDouble() * 1.05);
        assertThat(l.get("actualHeightMm").asDouble()).isEqualTo(before.get("designHeightMm").asDouble() * 0.98);
        double sum = 0;
        for (JsonNode z : l.get("zones")) {
            sum += z.get("widthMm").asDouble() * z.get("heightMm").asDouble();
        }
        assertThat(sum).as("the zones still cover the layout")
                .isCloseTo(l.get("actualWidthMm").asDouble() * l.get("actualHeightMm").asDouble(), Offset.offset(10.0));
        assertThat(fx.call(put(project + "/layouts/" + design.layoutId() + "/dimensions"), "consultant",
                Map.of("actualWidthMm", 3000, "actualHeightMm", 2000)).getResponse().getStatus()).isIn(404, 405);
        rejected(fx.call(put(wall()), "consultant", Map.of("wallWidthMm", 0, "wallHeightMm", 2900)), "WALL_INVALID", "above 0");
    }

    @Test
    void zonesMustFillTheLayoutAndStayWithinTheirLimits() throws Exception {
        // The fixture has one Zone of full height and, beside it, two of equal width above each other.
        double tall = sizes().stream().mapToDouble(z -> (double) z.get("heightMm")).max().orElseThrow();
        double column = sizes().stream().filter(z -> (double) z.get("heightMm") == tall)
                .mapToDouble(z -> (double) z.get("widthMm")).findFirst().orElseThrow();

        List<Map<String, Object>> sizes = moveDivider(tall, 50, 0);
        finds(resize(sizes), "ZONES_DO_NOT_FILL");
        rejected(fx.call(post(project + "/actual-bom/validate"), "consultant", null), "ACTUAL_BOM_INVALID", "gap or an overlap");
        assertThat(codes(resize(moveDivider(tall, 0, 50)))).contains("ZONES_DO_NOT_FILL");
        assertThat(codes(resize(moveDivider(tall, -50, 0)))).contains("ZONES_DO_NOT_FILL");

        assertThat(codes(resize(moveDivider(tall, 0, 0)))).as("back to a filled layout").isEmpty();
        assertThat(codes(resize(moveDivider(tall, 50, 50)))).containsExactly("FURNITURE_NOT_CHECKED");

        JsonNode tooNarrow = resize(moveDivider(tall, column * 0.3, column * 0.3));
        assertThat(codes(tooNarrow)).contains("ZONE_OUTSIDE_LIMITS").doesNotContain("ZONES_DO_NOT_FILL");

        rejected(fx.call(put(zones()), "consultant", Map.of("zones", sizes.subList(0, 2))), "ZONES_INVALID", "one size for each");
    }

    @Test
    void enteringTheWallAgainReplacesTheZoneSizesTypedEarlier() throws Exception {
        List<Map<String, Object>> published = sizes();
        double tall = published.stream().mapToDouble(z -> (double) z.get("heightMm")).max().orElseThrow();

        List<Map<String, Object>> typed = moveDivider(tall, 50, 50);
        resize(typed);
        assertSizes(typed, 1, 1);
        assertThat((double) typed.get(0).get("widthMm")).as("the typed sizes are not the published ones")
                .isNotCloseTo((double) published.get(0).get("widthMm"), Offset.offset(1.0));

        enterWall(1.05, 0.98);
        assertSizes(published, 1.05, 0.98);
    }

    @Test
    void anApprovedCheckIsMadeAgainOnTheValuesAsTheyAreAtApproval() throws Exception {
        fx.ok(post(project + "/actual-bom/validate"), "consultant", null);
        // After validation the project is locked, so a zone cannot be changed behind the check.
        assertThat(fx.call(put(zones()), "consultant", Map.of("zones", sizes())).getResponse().getStatus()).isEqualTo(409);
        // A change that reaches the data another way is still found at approval.
        jdbc.update("UPDATE project.project_zone SET width_mm = width_mm - 100 WHERE source_zone_id = ?", design.firstZoneId());
        rejected(fx.call(post(project + "/actual-bom/approve"), "consultant", null), "ACTUAL_BOM_INVALID", "gap or an overlap");
    }

    @Test
    void aZoneTallerThanItsPanelStaysBlocked() throws Exception {
        JsonNode p = enterWall(1, 1.1);
        finds(p, "TALLER_THAN_PANEL");
        for (JsonNode f : p.get("findings")) {
            if ("TALLER_THAN_PANEL".equals(f.get("code").asText())) {
                assertThat(f.get("resolution").asText()).isEqualTo("OPEN_DECISION");
            }
        }
        assertThat(fx.call(post(project + "/actual-bom/validate"), "consultant", null).getResponse().getStatus()).isEqualTo(422);
    }

    // ------------------------------------------------------------------ colours

    @Test
    void onlyAnOfferedColourIsChosenAndTheBomAndTpsFollowIt() throws Exception {
        JsonNode placement = layout().get("zones").get(0).get("placements").get(0);
        String url = project + "/placements/" + placement.get("placementId").asLong() + "/colour";
        rejected(fx.call(put(url), "consultant", Map.of("skuId", "WPC-FLUTED-P160-WHT")), "COLOUR_NOT_OFFERED", "does not offer");
        JsonNode third = layout().get("zones").get(2).get("placements").get(0);
        rejected(fx.call(put(project + "/placements/" + third.get("placementId").asLong() + "/colour"), "consultant",
                Map.of("skuId", PRIMARY)), "COLOUR_NOT_OFFERED", "does not offer");

        JsonNode p = fx.ok(put(url), "consultant", Map.of("skuId", PRIMARY_ALT));
        JsonNode changed = p.get("layouts").get(0).get("zones").get(0).get("placements").get(0);
        assertThat(changed.get("skuId").asText()).as("the Designer's placement is unchanged").isEqualTo(PRIMARY);
        assertThat(changed.get("chosenSkuId").asText()).isEqualTo(PRIMARY_ALT);
        finds(p, "BOM_DOES_NOT_MATCH_WALL");

        saveBom(PRIMARY_ALT, 24, 2);
        assertThat(codes(project())).isEmpty();
        String tps = approveAndRead();
        assertThat(tps).contains("Z1 " + PRIMARY_ALT);
    }

    // ------------------------------------------------------------------ furniture

    @Test
    void anOptionalItemMayBeLeftOutAndARequiredOneMayNot() throws Exception {
        JsonNode items = layout().get("wallItems");
        rejected(include(items.get(0), false), "ITEM_REQUIRED", "cannot be left out");
        assertThatThrownBy(() -> jdbc.update("UPDATE project.project_wall_item SET included = FALSE WHERE project_wall_item_id = ?",
                items.get(0).get("wallItemId").asLong())).hasMessageContaining("required_item_included");

        assertThat(include(items.get(1), false).getResponse().getStatus()).isEqualTo(200);
        approve();
        String document = fx.ok(post(project + "/tps"), "consultant", null).get("documentId").asText();
        assertThat(tpsText(document).split("On wall", -1)).as("one shelf is left").hasSize(2);
    }

    @Test
    void furnitureKeepsItsPlaceAndIsReportedWhenItNoLongerFits() throws Exception {
        // The optional shelf ends at 4100 mm; the wall is now shorter than that.
        JsonNode p = enterWall(0.95, 1);
        assertThat(p.get("layouts").get(0).get("wallItems").get(1).get("xMm").asInt()).isEqualTo(3500);
        finds(p, "FURNITURE_DOES_NOT_FIT");
        assertThat(p.get("findings").toString()).contains("Leave out an optional item");
        assertThat(include(layout().get("wallItems").get(1), false).getResponse().getStatus()).isEqualTo(200);
        saveBom(PRIMARY, 24, 1);
        assertThat(codes(project())).containsExactly("FURNITURE_NOT_CHECKED");

        fx.ok(put(project + "/furniture-check"), "consultant", Map.of("checked", true));
        assertThat(codes(project())).isEmpty();
        // The confirmation belongs to these sizes only.
        assertThat(codes(enterWall(0.96, 1))).containsExactly("FURNITURE_NOT_CHECKED");
    }

    @Test
    void furnitureMissingFromTheBomIsReported() throws Exception {
        saveBom(PRIMARY, 24, 1);
        assertThat(project().get("findings").toString()).contains("on the wall 2 time(s), but the Actual BOM has 1");
        include(layout().get("wallItems").get(1), false);
        assertThat(codes(project())).isEmpty();
    }

    // ------------------------------------------------------------------ quantity against area

    @Test
    void aShortfallBlocksApprovalAndMoreThanTheAreaDoesNot() throws Exception {
        saveBom(PRIMARY, 1, 2);
        assertThat(project().get("findings").toString()).contains("does not cover the area");
        rejected(fx.call(post(project + "/actual-bom/validate"), "consultant", null), "ACTUAL_BOM_INVALID", "does not cover the area");
        JsonNode line = null;
        for (JsonNode l : project().get("actualBom")) {
            line = l.get("lineNo").asInt() == 1 ? l : line;
        }
        assertThat(line.get("quantity").asInt()).as("the typed quantity is never changed").isEqualTo(1);
        saveBom(PRIMARY, 500, 2);
        approve();
    }

    // ------------------------------------------------------------------ older projects

    @Test
    void aProjectFromBeforeThisStepEntersItsWallAgainAndAWithdrawnDesignStaysUsable() throws Exception {
        String id = project.substring(project.lastIndexOf('/') + 1);
        jdbc.update("UPDATE project.project_configuration SET wall_purpose = NULL, wall_type = NULL "
                + "WHERE configuration_design_id = ?", id);
        jdbc.update("UPDATE project.project_layout SET wall_width_mm = NULL, wall_height_mm = NULL "
                + "WHERE configuration_design_id = ?", id);
        jdbc.update("UPDATE project.project_zone SET width_mm = NULL, height_mm = NULL WHERE configuration_design_id = ?", id);
        fx.ok(post("/api/design/designs/" + design.designId() + "/unpublish"), "designer", null);

        assertThat(codes(project())).containsExactlyInAnyOrder("WALL_DOES_NOT_MATCH", "WALL_NOT_ENTERED");
        rejected(fx.call(put(project + "/customer-wall"), "consultant", Map.of("wallPurpose", "STUDY", "wallType", "STRAIGHT")),
                "DESIGN_DOES_NOT_FIT_WALL", "not STUDY");
        fx.ok(put(project + "/customer-wall"), "consultant", Map.of("wallPurpose", "TV_UNIT", "wallType", "STRAIGHT"));
        assertThat(codes(enterWall(1, 1))).isEmpty();
        approve();
    }

    // ------------------------------------------------------------------ helpers

    private static Map<String, Object> shelf(int x, boolean required) {
        return Map.of("skuId", SHELF, "xMm", x, "yMm", 1200, "required", required, "clearOfFittings", true);
    }

    private JsonNode project() throws Exception {
        return fx.ok(get(project), "consultant", null);
    }

    private JsonNode layout() throws Exception {
        return project().get("layouts").get(0);
    }

    private String wall() {
        return project + "/layouts/" + design.layoutId() + "/wall";
    }

    private String zones() {
        return project + "/layouts/" + design.layoutId() + "/zones";
    }

    /** Enters a wall of the published size times the given factors. */
    private JsonNode enterWall(double width, double height) throws Exception {
        JsonNode published = layout().get("publishedWall");
        return fx.ok(put(wall()), "consultant", Map.of("wallWidthMm", published.get("widthMm").asDouble() * width,
                "wallHeightMm", published.get("heightMm").asDouble() * height));
    }

    private List<Map<String, Object>> sizes() throws Exception {
        List<Map<String, Object>> out = new ArrayList<>();
        for (JsonNode z : layout().get("zones")) {
            Map<String, Object> size = new HashMap<>();
            size.put("zoneId", z.get("sourceZoneId").asLong());
            size.put("widthMm", z.get("widthMm").asDouble());
            size.put("heightMm", z.get("heightMm").asDouble());
            out.add(size);
        }
        return out;
    }

    /** The project's Zones now have the given sizes times the given factors. */
    private void assertSizes(List<Map<String, Object>> expected, double width, double height) throws Exception {
        Map<Object, Map<String, Object>> now = new HashMap<>();
        sizes().forEach(z -> now.put(z.get("zoneId"), z));
        assertThat(now).hasSameSizeAs(expected);
        for (Map<String, Object> z : expected) {
            Map<String, Object> actual = now.get(z.get("zoneId"));
            assertThat((double) actual.get("widthMm")).isCloseTo((double) z.get("widthMm") * width, Offset.offset(0.01));
            assertThat((double) actual.get("heightMm")).isCloseTo((double) z.get("heightMm") * height, Offset.offset(0.01));
        }
    }

    /** The published sizes, with the full-height Zone narrower and the other two wider by the given amounts. */
    private List<Map<String, Object>> moveDivider(double tall, double narrower, double wider) throws Exception {
        enterWall(1, 1);
        List<Map<String, Object>> sizes = sizes();
        sizes.forEach(z -> z.merge("widthMm", (double) z.get("heightMm") == tall ? -narrower : wider,
                (a, b) -> (double) a + (double) b));
        return sizes;
    }

    private JsonNode resize(List<Map<String, Object>> sizes) throws Exception {
        return fx.ok(put(zones()), "consultant", Map.of("zones", sizes));
    }

    private MvcResult include(JsonNode item, boolean included) throws Exception {
        return fx.call(put(project + "/wall-items/" + item.get("wallItemId").asLong() + "/included"), "consultant",
                Map.of("included", included));
    }

    private void saveBom(String firstPanel, int quantity, int shelves) throws Exception {
        List<Map<String, Object>> lines = new ArrayList<>(FlowFixtures.otherPanels(design, true));
        lines.add(line(1, design.layoutId(), design.firstZoneId(), firstPanel, "PRIMARY", quantity, "PCS", null, true));
        lines.add(line(2, design.layoutId(), null, SHELF, "ADD_ON", shelves, "PCS", null, true));
        fx.ok(put(project + "/actual-bom"), "consultant", Map.of("lines", lines));
    }

    private void approve() throws Exception {
        fx.protect(project, "consultant");
    }

    private String approveAndRead() throws Exception {
        approve();
        return tpsText(fx.ok(post(project + "/tps"), "consultant", null).get("documentId").asText());
    }

    private String tpsText(String document) throws Exception {
        PdfReader reader = new PdfReader(fx.call(get(project + "/tps/" + document + "/content"), "consultant", null)
                .getResponse().getContentAsByteArray());
        StringBuilder text = new StringBuilder();
        for (int i = 1; i <= reader.getNumberOfPages(); i++) {
            text.append(new PdfTextExtractor(reader).getTextFromPage(i)).append(' ');
        }
        reader.close();
        return text.toString().replaceAll("\\s+", " ");
    }

    private static List<String> codes(JsonNode project) {
        return project.get("findings").findValuesAsText("code");
    }

    private static void finds(JsonNode project, String code) {
        assertThat(codes(project)).contains(code);
    }

    private void rejected(MvcResult r, String code, String text) throws Exception {
        String content = r.getResponse().getContentAsString();
        assertThat(r.getResponse().getStatus()).as(content).isEqualTo(422);
        assertThat(json.readTree(content).get("code").asText()).isEqualTo(code);
        assertThat(content).contains(text);
    }
}
