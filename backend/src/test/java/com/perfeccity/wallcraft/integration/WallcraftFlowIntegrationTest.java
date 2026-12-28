package com.perfeccity.wallcraft.integration;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end flow across all modules against PostgreSQL: Product Truth → Design Truth (DXF, DCEL geometry, placements,
 * Reference BOM, publication) → Project Truth (instantiation, Actual BOM lifecycle) → TPS PDF. Also covers the
 * role-based access matrix.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfiguration.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class WallcraftFlowIntegrationTest {

    private static final String PRIMARY = "WPC-FLUTED-P160-WAL";
    private static final String PRIMARY_ALT = "WPC-FLUTED-P160-OAK";
    private static final String OTHER_PROFILE = "WPC-FLAT-P200-GRY";
    private static final String OPTION = "LIT-PLIGHT-L01-STD";
    private static final String ADD_ON = "FUR-SHELF-S600-WAL";
    private static final String ADHESIVE = "ACC-ADH-A01-STD";
    private static final String OPTION_BASE_SHEET = "ST-PVC-BASE-10";
    private static final String OPTION_BACK_SHEET = "ST-PVC-BACK-05";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;

    private ResultActions call(MockHttpServletRequestBuilder req, String user, Object body) throws Exception {
        req = req.with(httpBasic(user, user + "-pw"));
        if (body != null) {
            req = req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        }
        return mvc.perform(req);
    }

    private JsonNode ok(MockHttpServletRequestBuilder req, String user, Object body) throws Exception {
        String content = call(req, user, body).andExpect(r -> {
            int s = r.getResponse().getStatus();
            assertThat(s).as(r.getResponse().getContentAsString()).isBetween(200, 299);
        }).andReturn().getResponse().getContentAsString();
        return content.isEmpty() ? null : json.readTree(content);
    }

    // ------------------------------------------------------------------ security

    @Test
    @Order(1)
    void accessMatrixIsEnforced() throws Exception {
        mvc.perform(get("/api/product/skus")).andExpect(status().isUnauthorized());
        call(get("/api/product/skus"), "consultant", null).andExpect(status().isOk());
        call(post("/api/product/masters/family"), "designer", Map.of("code", "X", "name", "X"))
                .andExpect(status().isForbidden());
        call(get("/api/design/designs"), "consultant", null).andExpect(status().isForbidden());
        call(get("/api/design/library/published"), "consultant", null).andExpect(status().isOk());
        call(get("/api/project/projects"), "designer", null).andExpect(status().isForbidden());
        call(get("/api/project/projects"), "admin", null).andExpect(status().isForbidden());
        call(get("/api/security/me"), "designer", null).andExpect(jsonPath("$.role").value("DESIGNER"));
    }

    /**
     * Full role matrix per module namespace (S2 §9.3, BR-70, AC-08, AC-09). The expected status is the security
     * decision only: 401/403, or "ok" meaning the request passed authorization (any non-401/403 status).
     */
    @ParameterizedTest(name = "{0} {1} as {2} -> {3}")
    @Order(1)
    @CsvSource({
            "GET,/api/product/skus,admin,ok", "GET,/api/product/skus,designer,ok", "GET,/api/product/skus,consultant,ok",
            "POST,/api/product/skus,admin,ok", "POST,/api/product/skus,designer,403", "POST,/api/product/skus,consultant,403",
            "PUT,/api/product/skus/X/status,designer,403", "DELETE,/api/product/skus/X,consultant,403",
            "GET,/api/design/designs,designer,ok", "GET,/api/design/designs,admin,403", "GET,/api/design/designs,consultant,403",
            "POST,/api/design/designs,consultant,403", "POST,/api/design/designs,admin,403",
            "GET,/api/design/library/published,designer,ok", "GET,/api/design/library/published,consultant,ok",
            "GET,/api/design/library/published,admin,403",
            "GET,/api/project/projects,consultant,ok", "GET,/api/project/projects,designer,403", "GET,/api/project/projects,admin,403",
            "POST,/api/project/projects,designer,403",
            // N-01: TPS documents are reached only through their project; the direct routes are closed to all roles.
            "GET,/api/tps/documents/X,consultant,403", "GET,/api/tps/documents/X/content,consultant,403",
            "GET,/api/tps/documents/X,designer,403", "GET,/api/tps/documents/X,admin,403",
            "GET,/api/unknown,admin,403", "GET,/api/product/skus,anonymous,401"})
    void roleMatrix(String method, String path, String user, String expected) throws Exception {
        MockHttpServletRequestBuilder req = switch (method) {
            case "GET" -> get(path);
            case "POST" -> post(path);
            case "PUT" -> put(path);
            default -> delete(path);
        };
        if (!"anonymous".equals(user)) {
            req = req.with(httpBasic(user, user + "-pw"));
        }
        if (!"GET".equals(method)) {
            req = req.contentType(MediaType.APPLICATION_JSON).content("{}");
        }
        int status = mvc.perform(req).andReturn().getResponse().getStatus();
        if ("ok".equals(expected)) {
            assertThat(status).as(method + " " + path + " as " + user).isNotIn(401, 403);
        } else {
            assertThat(status).as(method + " " + path + " as " + user).isEqualTo(Integer.parseInt(expected));
        }
    }

    // ------------------------------------------------------------------ product

    @Test
    @Order(2)
    void productTruthRules() throws Exception {
        JsonNode sku = ok(get("/api/product/skus/" + PRIMARY), "admin", null);
        assertThat(sku.get("specification").get("skuId").asString()).isEqualTo(PRIMARY);

        // Duplicate identity is rejected (skuId never reused).
        Map<String, Object> dup = skuRequest("WAL");
        call(post("/api/product/skus"), "admin", dup).andExpect(status().isConflict());

        // Identity attributes cannot be edited (BR-87b).
        call(put("/api/product/skus/" + PRIMARY), "admin", skuRequest("OAK"))
                .andExpect(r -> assertThat(r.getResponse().getStatus()).isIn(409, 422));

        JsonNode variants = ok(get("/api/product/skus/" + PRIMARY + "/variants"), "designer", null);
        assertThat(variants.toString()).contains(PRIMARY_ALT);
    }

    @Test
    @Order(2)
    void ownerNamedOptionSheetsExist() throws Exception {
        // C-05 (BR-94): ST-PVC-BASE-10 and ST-PVC-BACK-05 are OPTION products.
        for (String sku : List.of(OPTION_BASE_SHEET, OPTION_BACK_SHEET)) {
            JsonNode spec = ok(get("/api/product/skus/" + sku), "designer", null).get("specification");
            assertThat(spec.get("skuId").asString()).isEqualTo(sku);
            assertThat(spec.get("permittedClassifications").toString()).isEqualTo("[\"OPTION\"]");
        }
    }

    @Test
    @Order(2)
    void activationAndRetirementKeepIdentity() throws Exception {
        Map<String, Object> request = new java.util.HashMap<>(skuRequest("GRY"));
        request.put("name", "Activation test");
        String skuId = ok(post("/api/product/skus"), "admin", request).get("specification").get("skuId").asString();
        assertThat(skuId).isEqualTo("WPC-FLUTED-P160-GRY");

        // AC-19: activation changes status only; skuId is unchanged and no version exists.
        JsonNode inactive = ok(put("/api/product/skus/" + skuId + "/status"), "admin", Map.of("status", "INACTIVE"));
        assertThat(inactive.get("specification").get("skuId").asString()).isEqualTo(skuId);
        assertThat(inactive.toString()).doesNotContain("\"version\"");
        ok(put("/api/product/skus/" + skuId + "/status"), "admin", Map.of("status", "ACTIVE"));

        // AC-20: a retired skuId is never reissued.
        ok(delete("/api/product/skus/" + skuId), "admin", null);
        call(post("/api/product/skus"), "admin", request).andExpect(status().isConflict());
    }

    @Test
    @Order(2)
    void databaseEnforcesIdentityAndRetirement() {
        // Migration V2 triggers (BR-87a, BR-22): identity cannot change and SKUs cannot be physically deleted.
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
                "UPDATE product.sku SET variant_code = 'OAK' WHERE sku_id = ?", PRIMARY)).isInstanceOf(Exception.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
                "DELETE FROM product.sku WHERE sku_id = ?", PRIMARY)).isInstanceOf(Exception.class);
    }

    @Test
    @Order(2)
    void tpsSchemaHoldsNoProjectAssociation() {
        // C-01 (DR-21): the Project-to-TPS association lives only in the project schema.
        List<String> tpsColumns = jdbc.queryForList("SELECT column_name FROM information_schema.columns "
                + "WHERE table_schema = 'tps' AND table_name = 'tps_document'", String.class);
        assertThat(tpsColumns).isNotEmpty().doesNotContain("request_subject_id", "protection_reference");
        List<String> projectColumns = jdbc.queryForList("SELECT column_name FROM information_schema.columns "
                + "WHERE table_schema = 'project' AND table_name = 'project_tps_document'", String.class);
        assertThat(projectColumns).contains("tps_document_id", "configuration_design_id", "protection_reference");
    }

    // ------------------------------------------------------------------ end-to-end

    @Test
    @Order(3)
    void designToProjectToTps() throws Exception {
        // --- Design Truth
        JsonNode design = ok(post("/api/design/designs"), "designer",
                Map.of("name", "Living room feature wall", "wallType", "STRAIGHT"));
        String designId = design.get("designId").asString();
        long layoutId = design.get("layouts").get(0).get("layoutId").asLong();

        byte[] dxf = new ClassPathResource("straight-wall-3-zones.dxf").getContentAsByteArray();
        JsonNode dxfView = json.readTree(mvc.perform(multipart("/api/design/designs/" + designId + "/layouts/"
                        + layoutId + "/dxf").file(new MockMultipartFile("file", "wall.dxf", "application/dxf", dxf))
                        .with(httpBasic("designer", "designer-pw")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        List<String> dividers = new ArrayList<>();
        dxfView.get("entities").forEach(e -> {
            if ("DIVIDERS".equals(e.get("layer").asString())) {
                dividers.add(e.get("id").asString());
            }
        });
        assertThat(dividers).hasSize(2);

        // Publishing before geometry is blocked.
        call(post("/api/design/designs/" + designId + "/publish"), "designer", null)
                .andExpect(r -> assertThat(r.getResponse().getStatus()).isIn(409, 422));

        design = ok(post("/api/design/designs/" + designId + "/layouts/" + layoutId + "/geometry"), "designer",
                Map.of("entityIds", dividers, "originX", 0, "originY", 0, "confirmReset", false));
        JsonNode zones = design.get("layouts").get(0).get("zones");
        assertThat(zones).hasSize(3);
        long z1 = zones.get(0).get("zoneId").asLong();
        long z2 = zones.get(1).get("zoneId").asLong();

        ok(post("/api/design/designs/" + designId + "/zones/" + z1 + "/placements"), "designer",
                at(zones.get(0), PRIMARY, "PRIMARY"));
        // OD-Q33: a second Primary placement in the same Zone is rejected, even with the same skuId.
        call(post("/api/design/designs/" + designId + "/zones/" + z1 + "/placements"), "designer",
                at(zones.get(0), PRIMARY, "PRIMARY"))
                .andExpect(status().isUnprocessableEntity());
        // BR-90: a second distinct primary in the same zone is rejected.
        call(post("/api/design/designs/" + designId + "/zones/" + z1 + "/placements"), "designer",
                at(zones.get(0), OTHER_PROFILE, "PRIMARY"))
                .andExpect(status().isUnprocessableEntity());
        long z3 = zones.get(2).get("zoneId").asLong();
        design = ok(post("/api/design/designs/" + designId + "/zones/" + z2 + "/placements"), "designer",
                at(zones.get(1), OPTION, "OPTION"));
        // Placement outside its Zone is rejected (BR-30).
        call(post("/api/design/designs/" + designId + "/zones/" + z2 + "/placements"), "designer",
                at(zones.get(0), PRIMARY, "PRIMARY")).andExpect(status().isUnprocessableEntity());

        // Invalid Reference BOM: OPTION only, no primary → rejected (BR-100).
        call(put("/api/design/designs/" + designId + "/reference-bom"), "designer", Map.of("lines", List.of(
                bomLine(1, layoutId, null, OPTION, "OPTION", 2, "PCS", null))))
                .andExpect(status().isUnprocessableEntity());

        // OD-Q33 BOM extension: two PRIMARY lines in one Zone are rejected even for the same skuId.
        call(put("/api/design/designs/" + designId + "/reference-bom"), "designer", Map.of("lines", List.of(
                bomLine(1, layoutId, z1, PRIMARY, "PRIMARY", 12, "PCS", null),
                bomLine(2, layoutId, z1, PRIMARY, "PRIMARY", 12, "PCS", null))))
                .andExpect(status().isUnprocessableEntity());

        ok(put("/api/design/designs/" + designId + "/reference-bom"), "designer", Map.of("lines", List.of(
                bomLine(1, layoutId, z1, PRIMARY, "PRIMARY", 24, "PCS", null),
                bomLine(2, layoutId, z1, OPTION, "OPTION", 2, "PCS", 1),
                bomLine(3, layoutId, null, ADD_ON, "ADD_ON", 1, "PCS", 1),
                bomLine(4, layoutId, null, ADHESIVE, null, 6, "TUBE", null))));

        // OD-Q33 level B: Zones Z2 (OPTION only) and Z3 (empty) have no Primary SKU, so publication is blocked.
        String blocked = call(post("/api/design/designs/" + designId + "/publish"), "designer", null)
                .andExpect(status().isUnprocessableEntity()).andReturn().getResponse().getContentAsString();
        assertThat(blocked).contains("OD-Q33").contains("/" + zones.get(1).get("label").asString())
                .contains("/" + zones.get(2).get("label").asString());

        // OD-Q33: reuse of a Primary SKU across Zones is permitted (Z2 reuses Z1's Primary).
        ok(post("/api/design/designs/" + designId + "/zones/" + z2 + "/placements"), "designer",
                at(zones.get(1), PRIMARY, "PRIMARY"));
        ok(post("/api/design/designs/" + designId + "/zones/" + z3 + "/placements"), "designer",
                at(zones.get(2), PRIMARY_ALT, "PRIMARY"));

        new FlowFixtures(mvc, json).stateFacts(designId);
        design = ok(post("/api/design/designs/" + designId + "/publish"), "designer", null);
        assertThat(design.get("status").asString()).isEqualTo("PUBLISHED");
        String publication = design.get("publicationReference").asString();
        assertThat(publication).isEqualTo(designId + "-P1");
        // Published designs are not editable.
        call(put("/api/design/designs/" + designId), "designer", Map.of("name", "x"))
                .andExpect(status().isConflict());

        JsonNode library = ok(get("/api/design/library/published"), "consultant", null);
        assertThat(library.toString()).contains(designId);

        // --- Project Truth
        JsonNode project = ok(post("/api/project/projects"), "consultant", Map.of("designId", designId,
                "name", "Sharma residence", "siteName", "Flat 4B", "siteAddress", "Pune", "copyReferenceBom", true,
                "wallPurpose", "TV_UNIT", "wallType", "STRAIGHT"));
        String projectId = project.get("configurationDesignId").asString();
        assertThat(projectId).startsWith("PRJ-");
        assertThat(project.get("sourcePublicationReference").asString()).isEqualTo(publication);
        assertThat(project.get("actualBomState").asString()).isEqualTo("PREPARED");
        assertThat(project.get("actualBom")).hasSize(4);

        // D-01 / D-02: malformed Actual BOM requests are rejected with the project module's 422 problem, not a 500,
        // on both preview and save, and a rejected save leaves the prepared Actual BOM untouched.
        for (Object lines : malformedLines(projectLine(1, layoutId, z1, PRIMARY, "PRIMARY", 24, "PCS", null),
                projectLine(1, layoutId, z1, PRIMARY, "FOO", 24, "PCS", null),
                projectLine(1, layoutId, z1, PRIMARY, "primary", 24, "PCS", null))) {
            for (MockHttpServletRequestBuilder req : List.of(
                    post("/api/project/projects/" + projectId + "/actual-bom/preview"),
                    put("/api/project/projects/" + projectId + "/actual-bom"))) {
                call(req, "consultant", Map.of("lines", lines))
                        .andExpect(status().isUnprocessableEntity())
                        .andExpect(jsonPath("$.code").value("ACTUAL_BOM_INVALID"))
                        .andExpect(jsonPath("$.module").value("project"))
                        .andExpect(jsonPath("$.violations").isNotEmpty());
            }
        }
        JsonNode unchanged = ok(get("/api/project/projects/" + projectId), "consultant", null);
        assertThat(unchanged.get("actualBomState").asString()).isEqualTo("PREPARED");
        assertThat(unchanged.get("actualBom").toString()).isEqualTo(project.get("actualBom").toString());

        // OD-Q33 level C: the Consultant has no way to add a Primary placement to a Zone.
        long anyZone = project.get("layouts").get(0).get("zones").get(0).get("sourceZoneId").asLong();
        call(post("/api/project/projects/" + projectId + "/zones/" + anyZone + "/placements"), "consultant",
                at(zones.get(0), PRIMARY, "PRIMARY"))
                .andExpect(r -> assertThat(r.getResponse().getStatus()).isIn(404, 405));
        call(post("/api/project/projects/" + projectId + "/placements"), "consultant",
                at(zones.get(0), PRIMARY, "PRIMARY"))
                .andExpect(r -> assertThat(r.getResponse().getStatus()).isIn(404, 405));

        // TPS cannot be generated before protection (AC-04).
        call(post("/api/project/projects/" + projectId + "/tps"), "consultant", null).andExpect(status().isConflict());

        // WP-1 (OWN-1): placements are Designer-authored and read-only in a project. The former Consultant placement
        // edit endpoint is unavailable for every body, and the placement is unchanged.
        JsonNode placement = null;
        for (JsonNode z : project.get("layouts").get(0).get("zones")) {
            for (JsonNode pl : z.get("placements")) {
                if (placement == null && "PRIMARY".equals(pl.get("classification").asString())) {
                    placement = pl;
                }
            }
        }
        assertThat(placement).isNotNull();
        long placementId = placement.get("placementId").asLong();
        long placementZoneId = placement.get("sourceZoneId").asLong();
        JsonNode zone1 = null;
        JsonNode zone3 = null;
        for (JsonNode z : zones) {
            if (z.get("zoneId").asLong() == placementZoneId) {
                zone1 = z;
            } else if (zone3 == null) {
                zone3 = z;
            }
        }
        assertThat(zone1).isNotNull();
        assertThat(placement.get("designSkuId").asString()).isIn(PRIMARY, PRIMARY_ALT);
        String placementBefore = placement.toString();
        String rowBefore = placementRow(placementId);
        // Re-targeted (WP-1 §7.G): a different-profile SKU, a move out of the source Zone (containment stays covered
        // by ActualPlacementRulesTest), a negative X, and the former permitted variant swap within the source Zone.
        List<Map<String, Object>> edits = List.of(
                Map.of("skuId", OTHER_PROFILE, "xMm", zone1.get("centroidX").decimalValue(),
                        "yMm", zone1.get("centroidY").decimalValue()),
                Map.of("skuId", PRIMARY_ALT, "xMm", zone3.get("centroidX").decimalValue(),
                        "yMm", zone3.get("centroidY").decimalValue()),
                Map.of("skuId", PRIMARY_ALT, "xMm", -10, "yMm", 100),
                Map.of("skuId", PRIMARY_ALT, "xMm", zone1.get("centroidX").decimalValue(),
                        "yMm", zone1.get("centroidY").decimalValue()));
        for (Map<String, Object> edit : edits) {
            call(put("/api/project/projects/" + projectId + "/placements/" + placementId), "consultant", edit)
                    .andExpect(r -> assertThat(r.getResponse().getStatus()).as(edit.toString()).isIn(404, 405));
        }
        assertThat(placementRow(placementId)).isEqualTo(rowBefore);
        JsonNode placementAfter = null;
        for (JsonNode z : ok(get("/api/project/projects/" + projectId), "consultant", null)
                .get("layouts").get(0).get("zones")) {
            for (JsonNode pl : z.get("placements")) {
                if (pl.get("placementId").asLong() == placementId) {
                    placementAfter = pl;
                }
            }
        }
        assertThat(placementAfter).isNotNull();
        assertThat(placementAfter.toString()).isEqualTo(placementBefore);
        assertThat(placementAfter.get("skuId").asString()).isEqualTo(placement.get("designSkuId").asString());

        // The customer's wall is slightly smaller than the published one, so the Layout becomes 3980 × 2790.
        JsonNode sized = project.get("layouts").get(0);
        project = ok(put("/api/project/projects/" + projectId + "/layouts/" + layoutId + "/wall"), "consultant", Map.of(
                "wallWidthMm", sized.get("publishedWall").get("widthMm").asDouble() * 3980 / sized.get("designWidthMm").asDouble(),
                "wallHeightMm", sized.get("publishedWall").get("heightMm").asDouble() * 2790 / sized.get("designHeightMm").asDouble()));
        assertThat(project.get("layouts").get(0).get("actualWidthMm").decimalValue()).isEqualByComparingTo("3980");
        project = ok(post("/api/project/projects/" + projectId + "/adaptations"), "consultant",
                Map.of("sourceLayoutId", layoutId, "category", "OBSTRUCTION", "description", "Switchboard at 1200 mm"));
        assertThat(project.get("adaptations")).hasSize(1);

        // OD-Q33 BOM extension applies to the Actual BOM too.
        call(put("/api/project/projects/" + projectId + "/actual-bom"), "consultant", Map.of("lines", List.of(
                projectLine(1, layoutId, z1, PRIMARY_ALT, "PRIMARY", 13, "PCS", null),
                projectLine(2, layoutId, z1, PRIMARY_ALT, "PRIMARY", 13, "PCS", null))))
                .andExpect(status().isUnprocessableEntity());

        ok(put("/api/project/projects/" + projectId + "/actual-bom"), "consultant", Map.of("lines", List.of(
                projectLine(1, layoutId, z1, PRIMARY, "PRIMARY", 26, "PCS", null),
                projectLine(5, layoutId, z2, PRIMARY, "PRIMARY", 26, "PCS", null),
                projectLine(6, layoutId, z3, PRIMARY_ALT, "PRIMARY", 26, "PCS", null),
                projectLine(2, layoutId, z1, OPTION, "OPTION", 2, "PCS", 1),
                projectLine(4, layoutId, null, ADHESIVE, null, 7, "TUBE", null))));
        JsonNode variance = ok(get("/api/project/projects/" + projectId + "/actual-bom/variance"), "consultant", null);
        assertThat(variance.get("lines").size()).isGreaterThanOrEqualTo(4);

        call(post("/api/project/projects/" + projectId + "/actual-bom/approve"), "consultant", null)
                .andExpect(status().isConflict());
        ok(post("/api/project/projects/" + projectId + "/actual-bom/validate"), "consultant", null);
        // AC-04: TPS is refused while VALIDATED.
        call(post("/api/project/projects/" + projectId + "/tps"), "consultant", null).andExpect(status().isConflict());
        // Edits are locked outside PREPARED.
        call(post("/api/project/projects/" + projectId + "/adaptations"), "consultant",
                Map.of("category", "OTHER", "description", "x")).andExpect(status().isConflict());
        ok(post("/api/project/projects/" + projectId + "/actual-bom/approve"), "consultant", null);
        // AC-04: TPS is refused while APPROVED.
        call(post("/api/project/projects/" + projectId + "/tps"), "consultant", null).andExpect(status().isConflict());
        project = ok(post("/api/project/projects/" + projectId + "/actual-bom/protect"), "consultant",
                FlowFixtures.confirmation("APPR-" + projectId + "-1"));
        assertThat(project.get("actualBomState").asString()).isEqualTo("PROTECTED");
        assertThat(project.get("protectionReference").asString()).startsWith("PROT-" + projectId);
        call(post("/api/project/projects/" + projectId + "/actual-bom/reopen"), "consultant", null)
                .andExpect(status().isConflict());

        // --- TPS
        JsonNode tps = ok(post("/api/project/projects/" + projectId + "/tps"), "consultant", null);
        String documentId = tps.get("documentId").asString();
        assertThat(documentId).startsWith("TPS-");
        assertThat(tps.get("title").asString())
                .isEqualTo("TECHNICAL PRODUCTION SPECIFICATION — NOT A COMMERCIAL QUOTATION");
        // C-01: the TPS reference carries no project identity or protection reference.
        assertThat(tps.has("configurationDesignId")).isFalse();
        assertThat(tps.has("protectionReference")).isFalse();
        byte[] pdf = mvc.perform(get("/api/project/projects/" + projectId + "/tps/" + documentId + "/content")
                        .with(httpBasic("consultant", "consultant-pw")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        String text = pdfText(pdf);
        // C-03: no scaled Zone geometry or derived actual area; actual dimensions are stated only.
        assertThat(text).doesNotContainIgnoringCase("actual area").doesNotContain("shown proportionally")
                .contains("Layout size in this project").contains("3980 × 2790");
        // The association is recorded by Project (DR-16).
        assertThat(jdbc.queryForObject("SELECT configuration_design_id FROM project.project_tps_document "
                + "WHERE tps_document_id = ?", String.class, documentId)).isEqualTo(projectId);

        // The source design is untouched by project work (AC-03).
        JsonNode source = ok(get("/api/design/designs/" + designId), "designer", null);
        assertThat(source.get("layouts").get(0).get("zones").get(0).get("placements").get(0).get("skuId").asString())
                .isEqualTo(PRIMARY);
        assertThat(source.get("referenceBom")).hasSize(4);

        // Withdrawing keeps the design locked; the project keeps its snapshot and its Reference BOM.
        ok(post("/api/design/designs/" + designId + "/unpublish"), "designer", null);
        project = ok(get("/api/project/projects/" + projectId), "consultant", null);
        assertThat(project.get("sourceStillPublished").asBoolean()).isFalse();
        assertThat(project.get("sourceReferenceBomAvailable").asBoolean()).isTrue();
        assertThat(project.get("tpsDocuments")).hasSize(1);
    }

    @Test
    @Order(4)
    void malformedReferenceBomRequestsAreRejectedWithoutServerError() throws Exception {
        // D-01 / D-02 regression: unknown or wrongly cased classifications and null line elements must produce the
        // design module's 422 problem on validate and on save, and a rejected save must not change the stored BOM.
        JsonNode design = ok(post("/api/design/designs"), "designer",
                Map.of("name", "Malformed input probe", "wallType", "STRAIGHT"));
        String designId = design.get("designId").asString();
        long layoutId = design.get("layouts").get(0).get("layoutId").asLong();
        Map<String, Object> valid = bomLine(1, layoutId, null, PRIMARY, "PRIMARY", 3, "PCS", null);
        ok(put("/api/design/designs/" + designId + "/reference-bom"), "designer", Map.of("lines", List.of(valid)));
        String stored = ok(get("/api/design/designs/" + designId), "designer", null).get("referenceBom").toString();

        for (Object lines : malformedLines(valid, bomLine(1, layoutId, null, PRIMARY, "FOO", 3, "PCS", null),
                bomLine(1, layoutId, null, PRIMARY, "primary", 3, "PCS", null))) {
            for (MockHttpServletRequestBuilder req : List.of(
                    post("/api/design/designs/" + designId + "/reference-bom/validate"),
                    put("/api/design/designs/" + designId + "/reference-bom"))) {
                call(req, "designer", Map.of("lines", lines))
                        .andExpect(status().isUnprocessableEntity())
                        .andExpect(jsonPath("$.code").value("REFERENCE_BOM_INVALID"))
                        .andExpect(jsonPath("$.module").value("design"))
                        .andExpect(jsonPath("$.violations").isNotEmpty());
            }
        }
        assertThat(ok(get("/api/design/designs/" + designId), "designer", null).get("referenceBom").toString())
                .isEqualTo(stored);

        // The guard does not reject well-formed input: the valid line still validates, including with a null
        // classification left to the existing BOM validation.
        ok(post("/api/design/designs/" + designId + "/reference-bom/validate"), "designer",
                Map.of("lines", List.of(valid)));
        call(post("/api/design/designs/" + designId + "/reference-bom/validate"), "designer", Map.of("lines",
                List.of(valid, bomLine(2, layoutId, null, ADHESIVE, null, 1, "TUBE", null))))
                .andExpect(status().isOk());
    }

    /** Request bodies for the D-01 / D-02 regression: unknown, wrongly cased, null-only and mixed null lines. */
    private static List<Object> malformedLines(Map<String, Object> valid, Map<String, Object> unknownClassification,
                                               Map<String, Object> lowerCaseClassification) {
        java.util.List<Object> onlyNull = new ArrayList<>();
        onlyNull.add(null);
        java.util.List<Object> mixedNull = new ArrayList<>();
        mixedNull.add(valid);
        mixedNull.add(null);
        return List.of(List.of(unknownClassification), List.of(lowerCaseClassification), onlyNull, mixedNull);
    }

    /** The stored project placement row, all columns, as text. */
    private String placementRow(long placementId) {
        return jdbc.queryForMap("SELECT * FROM project.project_placement WHERE project_placement_id = ?", placementId)
                .toString();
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

    private static Map<String, Object> skuRequest(String variant) {
        return Map.of("familyCode", "WPC", "categoryCode", "FLUTED", "profileCode", "P160", "variantCode", variant,
                "name", "Dup", "unitOfMeasure", "PCS", "permittedClassifications", List.of("PRIMARY"),
                "technicalSpecifications", Map.of("INSTALLATION_METHOD", "ADHESIVE"));
    }

    private static Map<String, Object> at(JsonNode zone, String sku, String cls) {
        return Map.of("skuId", sku, "classification", cls, "xMm", zone.get("centroidX").decimalValue(),
                "yMm", zone.get("centroidY").decimalValue());
    }

    private static Map<String, Object> bomLine(int no, long layoutId, Long zoneId, String sku, String cls, int qty,
                                               String unit, Integer anchor) {
        Map<String, Object> m = new java.util.HashMap<>();
        m.put("lineNo", no);
        m.put("layoutId", layoutId);
        m.put("zoneId", zoneId);
        m.put("skuId", sku);
        m.put("classification", cls);
        m.put("quantity", qty);
        m.put("unit", unit);
        m.put("primaryAnchorLineNo", anchor);
        return m;
    }

    private static Map<String, Object> projectLine(int no, long layoutId, Long zoneId, String sku, String cls, int qty,
                                                   String unit, Integer anchor) {
        Map<String, Object> m = bomLine(no, layoutId, zoneId, sku, cls, qty, unit, anchor);
        m.put("sourceLayoutId", m.remove("layoutId"));
        m.put("sourceZoneId", m.remove("zoneId"));
        return m;
    }
}
