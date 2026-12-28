package com.perfeccity.wallcraft.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY_ALT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/** Build plan step 3A: the facts a published design states (contract 2). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfiguration.class)
class DesignFactsIntegrationTest {

    private static final String WHITE = "WPC-FLUTED-P160-WHT";
    private static final String OTHER_PRODUCT = "WPC-FLAT-P200-WHT";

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
    void aPublishedDesignGivesTheConsultantEveryFact() throws Exception {
        long placement = firstPlacement();
        double drawn = firstZone().get("drawnWidthMm").asDouble();
        fx.ok(put(base + "/zones/" + draft.firstZoneId() + "/limits"), "designer", limits(drawn - 100, drawn + 100));
        fx.ok(put(base + "/placements/" + placement + "/colours"), "designer", Map.of("skuIds", List.of(PRIMARY_ALT, WHITE)));
        fx.ok(post(base + "/publish"), "designer", null);

        JsonNode d = fx.ok(get("/api/design/library/published/" + draft.designId()), "consultant", null).get("design");
        JsonNode ref = d.get("reference");
        assertThat(ref.get("wallPurpose").asText()).isEqualTo("TV_UNIT");
        assertThat(ref.get("wallType").asText()).isEqualTo("STRAIGHT");
        assertThat(ref.get("room").asText()).isEqualTo("LIVING_ROOM");
        assertThat(ref.get("lightingType").asText()).isEqualTo("PROFILE");
        assertThat(ref.get("selectable").asBoolean()).isTrue();
        JsonNode layout = d.get("layouts").get(0);
        assertThat(layout.get("wall").get("widthMm").asInt()).isEqualTo(layout.get("widthMm").asInt() + 200);
        assertThat(layout.get("wall").get("layoutXMm").asInt()).isEqualTo(100);
        JsonNode zone = layout.get("zones").get(0);
        assertThat(zone.get("limits").get("minWidthMm").asDouble()).isEqualTo(drawn - 100);
        assertThat(zone.get("placements").get(0).get("offeredColours").toString())
                .isEqualTo("[\"" + PRIMARY_ALT + "\",\"" + WHITE + "\"]");
        assertThat(fx.ok(get("/api/product/skus/" + WHITE), "admin", null).get("roleLocked").asBoolean())
                .as("an offered colour is used as PRIMARY by the published design").isTrue();
    }

    @Test
    void eachMissingFactBlocksPublication() throws Exception {
        fx.ok(put(base + "/facts"), "designer", Map.of());
        blocked("wall purpose is not stated", "room is not stated", "lighting type is not stated");
        fx.stateFacts(draft.designId());

        jdbc.update("UPDATE design.layout SET wall_width_mm = NULL, wall_height_mm = NULL, wall_x_mm = NULL, "
                + "wall_y_mm = NULL WHERE design_id = ?", draft.designId());
        blocked("does not state the wall it was drawn for");
        fx.stateFacts(draft.designId());

        jdbc.update("UPDATE design.zone SET min_width_mm = NULL, max_width_mm = NULL, min_height_mm = NULL, "
                + "max_height_mm = NULL WHERE zone_id = ?", draft.firstZoneId());
        blocked("has no size limits");
        fx.stateFacts(draft.designId());
        fx.ok(post(base + "/publish"), "designer", null);
    }

    @Test
    void aDesignHasOneLightingTypeAndOnlyApprovedWallsAndRooms() throws Exception {
        for (Map<String, Object> facts : List.<Map<String, Object>>of(
                Map.of("lightingType", List.of("PROFILE", "COVE")), Map.of("lightingType", "PROFILE_AND_COVE"),
                Map.of("wallPurpose", "KITCHEN"), Map.of("room", "KITCHEN"))) {
            assertThat(fx.call(put(base + "/facts"), "designer", facts).getResponse().getStatus()).as(facts.toString())
                    .isEqualTo(400);
        }
        assertThat(design().get("lightingType").asText()).isEqualTo("PROFILE");
        fx.ok(put(base + "/facts"), "designer",
                Map.of("wallPurpose", "TV_UNIT", "room", "BEDROOM", "lightingType", "COVE"));
        // The Reference BOM holds a Profile Light, recorded as such by Admin.
        blocked("states lighting type COVE, but " + OPTION + " is a PROFILE light");
        fx.ok(put(base + "/facts"), "designer",
                Map.of("wallPurpose", "TV_UNIT", "room", "BEDROOM", "lightingType", "NONE"));
        blocked("states lighting type NONE");
        fx.ok(put(base + "/facts"), "designer",
                Map.of("wallPurpose", "TV_UNIT", "room", "BEDROOM", "lightingType", "PROFILE"));
        fx.ok(post(base + "/publish"), "designer", null);
    }

    @Test
    void theLayoutMustLieOnItsWall() throws Exception {
        JsonNode l = design().get("layouts").get(0);
        int width = l.get("widthMm").asInt();
        int height = l.get("heightMm").asInt();
        rejected(wall(width - 1, height, 0, 0), "WALL_INVALID", "extends past the wall width");
        rejected(wall(width + 100, height, 101, 0), "WALL_INVALID", "extends past the wall width");
        rejected(wall(width, height - 1, 0, 0), "WALL_INVALID", "extends past the wall height");
        rejected(wall(width, height, -1, 0), "WALL_INVALID", "0 or more");
        assertThat(wall(width, height, 0, 0).getResponse().getStatus()).as("a Layout may fill the wall").isEqualTo(200);
        assertThat(wall(width + 500, height + 300, 250, 100).getResponse().getStatus()).isEqualTo(200);

        // A Layout that no longer fits its wall after a later change is caught at publication.
        jdbc.update("UPDATE design.layout SET wall_width_mm = ? WHERE design_id = ?", width - 10, draft.designId());
        blocked("extends past the wall width");
    }

    @Test
    void zoneLimitsAreOrderedAndIncludeTheDrawnSize() throws Exception {
        double drawn = firstZone().get("drawnWidthMm").asDouble();
        rejected(limit(limits(drawn + 100, drawn - 100)), "ZONE_LIMITS_INVALID", "minimum is above the maximum");
        rejected(limit(limits(drawn + 10, drawn + 100)), "ZONE_LIMITS_INVALID", "drawn size is outside the limits");
        rejected(limit(limits(0, drawn)), "ZONE_LIMITS_INVALID", "above 0");
        Map<String, Object> partial = new HashMap<>(limits(drawn, drawn));
        partial.remove("maxHeightMm");
        rejected(limit(partial), "ZONE_LIMITS_INVALID", "minimum and a maximum");
        assertThat(limit(limits(drawn - 50, drawn + 50)).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void aZoneOfAnotherShapeTakesNoLimitsAndNeedsNone() throws Exception {
        jdbc.update("UPDATE design.zone SET min_width_mm = NULL, max_width_mm = NULL, min_height_mm = NULL, "
                + "max_height_mm = NULL, polygon = '[[0,0],[600,0],[600,1000],[300,1000],[300,2800],[0,2800]]' "
                + "WHERE zone_id = ?", draft.firstZoneId());
        rejected(limit(limits(300, 900)), "ZONE_LIMITS_INVALID", "not rectangular");
        assertThat(design().get("publicationBlockers").toString()).doesNotContain("size limits");
    }

    @Test
    void onlyLinkedColoursOfAPlacedWallPanelAreOffered() throws Exception {
        long panel = firstPlacement();
        rejected(offer(panel, OTHER_PRODUCT), "COLOURS_INVALID", "not an active, linked colour");
        rejected(offer(panel, "NO-SUCH-SKU-X"), "COLOURS_INVALID", "not an active, linked colour");
        rejected(offer(panel, PRIMARY), "COLOURS_INVALID", "always available");
        JsonNode d = fx.ok(post(base + "/zones/" + draft.firstZoneId() + "/placements"), "designer",
                Map.of("skuId", OPTION, "classification", "OPTION"));
        long light = 0;
        for (JsonNode p : d.get("layouts").get(0).get("zones").get(0).get("placements")) {
            light = "OPTION".equals(p.get("classification").asText()) ? p.get("placementId").asLong() : light;
        }
        rejected(offer(light, WHITE), "COLOURS_INVALID", "wall panels only");
        assertThat(offer(panel, PRIMARY_ALT).getResponse().getStatus()).isEqualTo(200);

        // The offer is checked again at publication: here the panel was changed to another product afterwards.
        fx.ok(put(base + "/placements/" + panel), "designer", Map.of("skuId", OTHER_PRODUCT, "classification", "PRIMARY"));
        blocked(PRIMARY_ALT + " is not an active, linked colour of " + OTHER_PRODUCT);
        fx.ok(put(base + "/placements/" + panel + "/colours"), "designer", Map.of("skuIds", List.of()));
        assertThat(design().get("publicationBlockers")).isEmpty();
    }

    @Test
    void aDesignPublishedBeforeTheseFactsServesOldProjectsButNoNewOnes() throws Exception {
        fx.ok(post(base + "/publish"), "designer", null);
        String project = "/api/project/projects/" + fx.preparedProject("consultant", draft);
        // The state of a design published before step 3A.
        jdbc.update("UPDATE design.design_template SET wall_purpose = NULL, room = NULL, lighting_type = NULL "
                + "WHERE design_id = ?", draft.designId());
        MvcResult r = fx.call(post("/api/project/projects"), "consultant", Map.of("designId", draft.designId(),
                "name", "New", "siteName", "Site", "siteAddress", "Address", "copyReferenceBom", false));
        rejected(r, "DESIGN_INCOMPLETE", "copy it");
        fx.ok(get(project + "/actual-bom/variance"), "consultant", null);

        JsonNode copy = fx.ok(post(base + "/copy"), "designer", null);
        String copyId = copy.get("designId").asText();
        fx.stateFacts(copyId);
        fx.ok(post("/api/design/designs/" + copyId + "/publish"), "designer", null);
        fx.ok(post("/api/project/projects"), "consultant", Map.of("designId", copyId, "name", "New",
                "siteName", "Site", "siteAddress", "Address", "copyReferenceBom", true));
    }

    @Test
    void theDatabaseRefusesIncompleteOrUnknownFacts() {
        assertThatThrownBy(() -> jdbc.update("UPDATE design.zone SET max_width_mm = NULL WHERE zone_id = ?",
                draft.firstZoneId())).hasMessageContaining("zone_limits_complete");
        assertThatThrownBy(() -> jdbc.update("UPDATE design.layout SET wall_x_mm = NULL WHERE design_id = ?",
                draft.designId())).hasMessageContaining("layout_wall_complete");
        assertThatThrownBy(() -> jdbc.update("UPDATE design.design_template SET room = 'KITCHEN' WHERE design_id = ?",
                draft.designId())).isInstanceOf(Exception.class);
    }

    // ------------------------------------------------------------------ helpers

    private JsonNode design() throws Exception {
        return fx.ok(get(base), "designer", null);
    }

    private JsonNode firstZone() throws Exception {
        return design().get("layouts").get(0).get("zones").get(0);
    }

    private long firstPlacement() throws Exception {
        return firstZone().get("placements").get(0).get("placementId").asLong();
    }

    private Map<String, Object> limits(double minWidth, double maxWidth) throws Exception {
        double height = firstZone().get("drawnHeightMm").asDouble();
        return Map.of("minWidthMm", minWidth, "maxWidthMm", maxWidth, "minHeightMm", height, "maxHeightMm", height);
    }

    private MvcResult limit(Map<String, Object> body) throws Exception {
        return fx.call(put(base + "/zones/" + draft.firstZoneId() + "/limits"), "designer", body);
    }

    private MvcResult wall(int width, int height, int x, int y) throws Exception {
        return fx.call(put(base + "/layouts/" + draft.layoutId() + "/wall"), "designer",
                Map.of("wallWidthMm", width, "wallHeightMm", height, "xMm", x, "yMm", y));
    }

    private MvcResult offer(long placementId, String sku) throws Exception {
        return fx.call(put(base + "/placements/" + placementId + "/colours"), "designer", Map.of("skuIds", List.of(sku)));
    }

    private void blocked(String... texts) throws Exception {
        MvcResult r = fx.call(post(base + "/publish"), "designer", null);
        for (String t : texts) {
            rejected(r, "PUBLICATION_BLOCKED", t);
        }
    }

    private void rejected(MvcResult r, String code, String text) throws Exception {
        String content = r.getResponse().getContentAsString();
        assertThat(r.getResponse().getStatus()).as(content).isEqualTo(422);
        assertThat(json.readTree(content).get("code").asText()).isEqualTo(code);
        assertThat(content).contains(text);
    }
}
