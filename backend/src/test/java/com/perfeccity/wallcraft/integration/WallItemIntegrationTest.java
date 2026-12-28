package com.perfeccity.wallcraft.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.perfeccity.wallcraft.integration.FlowFixtures.OPTION;
import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY;
import static com.perfeccity.wallcraft.integration.FlowFixtures.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/** Build plan step 3B: furniture and decor lights on the wall, outside zones (BR-30 as approved 2026-12-28). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfiguration.class)
class WallItemIntegrationTest {

    /** 600 × 40 mm, clearance recorded as not needed. */
    private static final String SHELF = "FUR-SHELF-S600-WAL";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;

    private FlowFixtures fx;
    private FlowFixtures.Published draft;
    private String base;

    @BeforeEach
    void setUp() throws Exception {
        fx = new FlowFixtures(mvc, json);
        draft = fx.publishableDraft();
        base = "/api/design/designs/" + draft.designId();
    }

    @Test
    void furnitureCrossesZonesAndReachesTheProjectAndTheTps() throws Exception {
        // The right edge of the leftmost zone is a seam between two zones.
        double edge = Double.MAX_VALUE;
        for (JsonNode zone : design().get("layouts").get(0).get("zones")) {
            edge = Math.min(edge, rightEdge(zone));
        }
        int seam = (int) Math.round(edge);
        // One shelf across the seam, and one that sits partly above the layout, which ends 100 mm below the wall's top.
        fx.ok(post(items()), "designer", item(seam - 300, 1200, true));
        fx.ok(post(items()), "designer", item(0, 2860, false));
        fx.ok(put(base + "/reference-bom"), "designer", Map.of("lines", List.of(
                line(1, draft.layoutId(), draft.firstZoneId(), PRIMARY, "PRIMARY", 24, "PCS", null, false),
                line(2, draft.layoutId(), null, SHELF, "ADD_ON", 2, "PCS", null, false),
                FlowFixtures.otherPanels(draft, false).get(0), FlowFixtures.otherPanels(draft, false).get(1))));
        fx.ok(post(base + "/publish"), "designer", null);

        JsonNode published = fx.ok(get("/api/design/library/published/" + draft.designId()), "consultant", null)
                .get("design").get("layouts").get(0).get("wallItems");
        assertThat(published).hasSize(2);
        assertThat(published.get(0).get("required").asBoolean()).isTrue();
        assertThat(published.get(1).get("required").asBoolean()).isFalse();

        String project = "/api/project/projects/" + fx.preparedProject("consultant", draft);
        JsonNode copied = fx.ok(get(project), "consultant", null).get("layouts").get(0).get("wallItems");
        assertThat(copied).hasSize(2);
        assertThat(copied.get(0).get("xMm").asInt()).isEqualTo(seam - 300);
        long itemId = copied.get(0).get("wallItemId").asLong();
        assertThat(fx.call(put(project + "/wall-items/" + itemId), "consultant", item(0, 0, true)).getResponse().getStatus())
                .as("nobody moves furniture in a project").isIn(404, 405);

        for (String step : List.of("validate", "approve", "protect")) {
            fx.ok(post(project + "/actual-bom/" + step), "consultant", null);
        }
        String document = fx.ok(post(project + "/tps"), "consultant", null).get("documentId").asText();
        byte[] pdf = fx.call(get(project + "/tps/" + document + "/content"), "consultant", null).getResponse()
                .getContentAsByteArray();
        StringBuilder text = new StringBuilder();
        PdfReader reader = new PdfReader(pdf);
        for (int i = 1; i <= reader.getNumberOfPages(); i++) {
            text.append(new PdfTextExtractor(reader).getTextFromPage(i)).append(' ');
        }
        reader.close();
        assertThat(text.toString().replaceAll("\\s+", " ")).contains("On wall").contains("bottom-left");
    }

    @Test
    void furnitureIsNotPlacedInAZone() throws Exception {
        rejected(fx.call(post(base + "/zones/" + draft.firstZoneId() + "/placements"), "designer",
                Map.of("skuId", SHELF, "classification", "ADD_ON")), "PLACEMENT_INVALID", "placed on the wall, not in a Zone");
        // A draft from before this rule keeps its placement but must be corrected before publication.
        jdbc.update("INSERT INTO design.placement (zone_id, sku_id, classification) VALUES (?, ?, 'ADD_ON')",
                draft.firstZoneId(), SHELF);
        blocked("is placed in a Zone; place it on the wall instead");
        jdbc.update("DELETE FROM design.placement WHERE zone_id = ? AND classification = 'ADD_ON'", draft.firstZoneId());
        fx.ok(put(base + "/reference-bom"), "designer", Map.of("lines", List.of(
                line(1, draft.layoutId(), draft.firstZoneId(), PRIMARY, "PRIMARY", 24, "PCS", null, false),
                line(2, draft.layoutId(), draft.firstZoneId(), SHELF, "ADD_ON", 1, "PCS", null, false))));
        blocked("must not name a Zone");
    }

    @Test
    void anItemStaysOnTheWallIsMarkedAndDoesNotOverlap() throws Exception {
        rejected(place(item(4200 - 599, 0, true)), "WALL_ITEM_INVALID", "extends past the wall");
        Map<String, Object> unmarked = new HashMap<>(item(0, 0, true));
        unmarked.remove("required");
        rejected(place(unmarked), "WALL_ITEM_INVALID", "required or optional");
        Map<String, Object> panel = new HashMap<>(item(0, 0, true));
        panel.put("skuId", PRIMARY);
        rejected(place(panel), "WALL_ITEM_INVALID", "not permitted to carry classification ADD_ON");

        JsonNode d = fx.ok(post(items()), "designer", item(1000, 1000, true));
        long first = d.get("layouts").get(0).get("wallItems").get(0).get("wallItemId").asLong();
        rejected(place(item(1599, 1039, false)), "WALL_ITEM_INVALID", "overlaps");
        fx.ok(post(items()), "designer", item(1600, 1000, false));
        // Moving an item is checked against the others, not against itself.
        fx.ok(put(base + "/wall-items/" + first), "designer", item(990, 1000, true));
        rejected(fx.call(put(base + "/wall-items/" + first), "designer", item(1010, 1000, true)), "WALL_ITEM_INVALID",
                "overlaps");
        fx.ok(delete(base + "/wall-items/" + first), "designer", null);
        assertThat(design().get("layouts").get(0).get("wallItems")).hasSize(1);
    }

    @Test
    void theWallIsStatedFirstAndCheckedAgainAtPublication() throws Exception {
        fx.ok(post(items()), "designer", item(3500, 0, true));
        fx.ok(put(base + "/layouts/" + draft.layoutId() + "/wall"), "designer",
                Map.of("wallWidthMm", 4000, "wallHeightMm", 2900, "xMm", 0, "yMm", 0));
        blocked("extends past the wall");
        jdbc.update("UPDATE design.layout SET wall_width_mm = NULL, wall_height_mm = NULL, wall_x_mm = NULL, "
                + "wall_y_mm = NULL WHERE design_id = ?", draft.designId());
        rejected(place(item(0, 0, true)), "WALL_ITEM_INVALID", "State the wall");
    }

    @Test
    void theCheckAgainstLightsAndTrimsIsMadeAgainWhenTheyChange() throws Exception {
        Map<String, Object> unchecked = new HashMap<>(item(0, 0, true));
        unchecked.put("clearOfFittings", false);
        JsonNode d = fx.ok(post(items()), "designer", unchecked);
        long id = d.get("layouts").get(0).get("wallItems").get(0).get("wallItemId").asLong();
        blocked("does not block the installation");
        fx.ok(put(base + "/wall-items/" + id), "designer", item(0, 0, true));
        assertThat(design().get("publicationBlockers")).isEmpty();
        fx.ok(post(base + "/zones/" + draft.firstZoneId() + "/placements"), "designer",
                Map.of("skuId", OPTION, "classification", "OPTION"));
        blocked("does not block the installation");
    }

    @Test
    void aCopyKeepsItsFurniture() throws Exception {
        fx.ok(post(items()), "designer", item(500, 600, false));
        fx.ok(post(base + "/publish"), "designer", null);
        JsonNode copy = fx.ok(post(base + "/copy"), "designer", null);
        JsonNode i = copy.get("layouts").get(0).get("wallItems").get(0);
        assertThat(i.get("xMm").asInt()).isEqualTo(500);
        assertThat(i.get("required").asBoolean()).isFalse();
        assertThat(copy.get("publicationBlockers")).isEmpty();
    }

    @Test
    void anOptionProductWithoutALightingStatementBlocksPublication() throws Exception {
        jdbc.update("UPDATE product.sku SET option_lighting = NULL WHERE sku_id = ?", OPTION);
        try {
            blocked("does not state whether it is part of a Profile or Cove light");
        } finally {
            jdbc.update("UPDATE product.sku SET option_lighting = 'PROFILE' WHERE sku_id = ?", OPTION);
        }
        fx.ok(post(base + "/publish"), "designer", null);
    }

    // ------------------------------------------------------------------ helpers

    private static double rightEdge(JsonNode zone) {
        double max = 0;
        for (JsonNode p : zone.get("polygon")) {
            max = Math.max(max, p.get(0).asDouble());
        }
        // The layout starts 100 mm from the left of the wall.
        return max + 100;
    }

    private String items() {
        return base + "/layouts/" + draft.layoutId() + "/wall-items";
    }

    private static Map<String, Object> item(int x, int y, boolean required) {
        return Map.of("skuId", SHELF, "xMm", x, "yMm", y, "required", required, "clearOfFittings", true);
    }

    private MvcResult place(Map<String, Object> item) throws Exception {
        return fx.call(post(items()), "designer", item);
    }

    private JsonNode design() throws Exception {
        return fx.ok(get(base), "designer", null);
    }

    private void blocked(String text) throws Exception {
        rejected(fx.call(post(base + "/publish"), "designer", null), "PUBLICATION_BLOCKED", text);
    }

    private void rejected(MvcResult r, String code, String text) throws Exception {
        String content = r.getResponse().getContentAsString();
        assertThat(r.getResponse().getStatus()).as(content).isEqualTo(422);
        assertThat(json.readTree(content).get("code").asText()).isEqualTo(code);
        assertThat(content).contains(text);
    }
}
