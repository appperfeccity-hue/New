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

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY;
import static com.perfeccity.wallcraft.integration.FlowFixtures.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * RC-4 regression. A bulk delete of BOM lines must not discard the changes the same request makes to the design, its
 * layout or the project afterwards. Before the correction, the bulk deletes cleared the persistence context: the
 * entities loaded earlier became detached, so their later changes were never written, although the request
 * returned 200. Every assertion here reads the database row, not the response.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfiguration.class)
class BulkDeletePersistenceIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;

    private FlowFixtures fx;

    @BeforeEach
    void setUp() {
        fx = new FlowFixtures(mvc, json);
    }

    // ------------------------------------------------------------------ design

    @Test
    void layoutResizeWithConfirmedResetPersistsTheNewDimensionsAndClearsTheGeometryRecord() throws Exception {
        FlowFixtures.Published d = fx.publishableDraft();
        Timestamp before = designUpdatedAt(d.designId());

        fx.ok(put("/api/design/designs/" + d.designId() + "/layouts/" + d.layoutId()), "designer",
                Map.of("widthMm", 5000, "heightMm", 2800, "confirmReset", true));

        Map<String, Object> row = jdbc.queryForMap("SELECT width_mm, height_mm, geometry_status, geometry_fingerprint,"
                + " geometry_input, geometry_stats FROM design.layout WHERE layout_id = ?", d.layoutId());
        assertThat(((Number) row.get("width_mm")).intValue()).isEqualTo(5000);
        assertThat(((Number) row.get("height_mm")).intValue()).isEqualTo(2800);
        assertThat(row.get("geometry_status")).isEqualTo("NONE");
        assertThat(row.get("geometry_fingerprint")).isNull();
        assertThat(row.get("geometry_input")).isNull();
        assertThat(row.get("geometry_stats")).isNull();
        assertThat(count("SELECT count(*) FROM design.zone WHERE layout_id = ?", d.layoutId())).isZero();
        assertThat(designUpdatedAt(d.designId())).isAfter(before);
    }

    @Test
    void geometryReprocessingWithConfirmedResetRecordsTheNewGeometry() throws Exception {
        FlowFixtures.Published d = fx.publishableDraft();
        String base = "/api/design/designs/" + d.designId() + "/layouts/" + d.layoutId();
        String fingerprintBefore = jdbc.queryForObject(
                "SELECT geometry_fingerprint FROM design.layout WHERE layout_id = ?", String.class, d.layoutId());
        Timestamp before = designUpdatedAt(d.designId());

        List<String> dividers = new ArrayList<>();
        fx.ok(get(base + "/dxf"), "designer", null).get("entities").forEach(e -> {
            if ("DIVIDERS".equals(e.get("layer").asText())) {
                dividers.add(e.get("id").asText());
            }
        });
        List<String> oneDivider = dividers.subList(0, 1);
        fx.ok(post(base + "/geometry"), "designer",
                Map.of("entityIds", oneDivider, "originX", 0, "originY", 0, "confirmReset", true));

        assertThat(count("SELECT count(*) FROM design.zone WHERE layout_id = ?", d.layoutId())).isEqualTo(2);
        Map<String, Object> row = jdbc.queryForMap("SELECT geometry_status, geometry_fingerprint,"
                + " geometry_input::text AS input, geometry_stats::text AS stats FROM design.layout WHERE layout_id = ?",
                d.layoutId());
        assertThat(row.get("geometry_status")).isEqualTo("VALIDATED");
        assertThat(row.get("geometry_fingerprint")).isNotNull().isNotEqualTo(fingerprintBefore);
        JsonNode input = json.readTree((String) row.get("input"));
        JsonNode stats = json.readTree((String) row.get("stats"));
        assertThat(input.get("entityIds")).hasSize(1);
        assertThat(input.get("entityIds").get(0).asText()).isEqualTo(oneDivider.get(0));
        assertThat(stats.get("zones").asInt()).isEqualTo(2);
        assertThat(designUpdatedAt(d.designId())).isAfter(before);
    }

    @Test
    void referenceBomSaveAdvancesTheDesignModificationTime() throws Exception {
        FlowFixtures.Published d = fx.publishableDraft();
        Timestamp before = designUpdatedAt(d.designId());

        fx.ok(put("/api/design/designs/" + d.designId() + "/reference-bom"), "designer", Map.of("lines", List.of(
                line(1, d.layoutId(), d.firstZoneId(), PRIMARY, "PRIMARY", 30, "PCS", null, false))));

        assertThat(designUpdatedAt(d.designId())).isAfter(before);
    }

    // ------------------------------------------------------------------ project

    @Test
    void actualBomSaveAdvancesTheProjectModificationTime() throws Exception {
        FlowFixtures.Published d = fx.publishedDesign();
        String projectId = fx.preparedProject("consultant", d);
        Timestamp before = projectUpdatedAt(projectId);

        fx.ok(put("/api/project/projects/" + projectId + "/actual-bom"), "consultant", Map.of("lines", List.of(
                line(1, d.layoutId(), d.firstZoneId(), PRIMARY, "PRIMARY", 30, "PCS", null, true))));

        assertThat(projectUpdatedAt(projectId)).isAfter(before);
    }

    @Test
    void referenceBomCopyAdvancesTheProjectModificationTime() throws Exception {
        FlowFixtures.Published d = fx.publishedDesign();
        String projectId = fx.preparedProject("consultant", d);
        Timestamp before = projectUpdatedAt(projectId);

        fx.ok(post("/api/project/projects/" + projectId + "/actual-bom/copy-reference"), "consultant", null);

        assertThat(projectUpdatedAt(projectId)).isAfter(before);
    }

    // ------------------------------------------------------------------ helpers

    private Timestamp designUpdatedAt(String designId) {
        return jdbc.queryForObject("SELECT updated_at FROM design.design_template WHERE design_id = ?",
                Timestamp.class, designId);
    }

    private Timestamp projectUpdatedAt(String projectId) {
        return jdbc.queryForObject("SELECT updated_at FROM project.project_configuration"
                + " WHERE configuration_design_id = ?", Timestamp.class, projectId);
    }

    private int count(String sql, Object arg) {
        Integer n = jdbc.queryForObject(sql, Integer.class, arg);
        return n == null ? 0 : n;
    }
}
