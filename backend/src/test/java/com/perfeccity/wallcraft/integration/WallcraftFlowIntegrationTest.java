package com.perfeccity.wallcraft.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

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
@ActiveProfiles("it")
@Import(PostgresContainerConfiguration.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class WallcraftFlowIntegrationTest {

    private static final String PRIMARY = "WPC-FLUTED-P160-WAL";
    private static final String PRIMARY_ALT = "WPC-FLUTED-P160-OAK";
    private static final String OTHER_PROFILE = "WPC-FLAT-P200-GRY";
    private static final String OPTION = "LIT-PLIGHT-L01-STD";
    private static final String ADD_ON = "FUR-SHELF-S600-WAL";
    private static final String ADHESIVE = "ACC-ADH-A01-STD";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;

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

    // ------------------------------------------------------------------ product

    @Test
    @Order(2)
    void productTruthRules() throws Exception {
        JsonNode sku = ok(get("/api/product/skus/" + PRIMARY), "admin", null);
        assertThat(sku.get("specification").get("skuId").asText()).isEqualTo(PRIMARY);

        // Duplicate identity is rejected (skuId never reused).
        Map<String, Object> dup = skuRequest("WAL");
        call(post("/api/product/skus"), "admin", dup).andExpect(status().isConflict());

        // Identity attributes cannot be edited (BR-87b).
        call(put("/api/product/skus/" + PRIMARY), "admin", skuRequest("OAK"))
                .andExpect(r -> assertThat(r.getResponse().getStatus()).isIn(409, 422));

        JsonNode variants = ok(get("/api/product/skus/" + PRIMARY + "/variants"), "designer", null);
        assertThat(variants.toString()).contains(PRIMARY_ALT);
    }

    // ------------------------------------------------------------------ end-to-end

    @Test
    @Order(3)
    void designToProjectToTps() throws Exception {
        // --- Design Truth
        JsonNode design = ok(post("/api/design/designs"), "designer",
                Map.of("name", "Living room feature wall", "wallType", "STRAIGHT"));
        String designId = design.get("designId").asText();
        long layoutId = design.get("layouts").get(0).get("layoutId").asLong();

        byte[] dxf = new ClassPathResource("straight-wall-3-zones.dxf").getContentAsByteArray();
        JsonNode dxfView = json.readTree(mvc.perform(multipart("/api/design/designs/" + designId + "/layouts/"
                        + layoutId + "/dxf").file(new MockMultipartFile("file", "wall.dxf", "application/dxf", dxf))
                        .with(httpBasic("designer", "designer-pw")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        List<String> dividers = new ArrayList<>();
        dxfView.get("entities").forEach(e -> {
            if ("DIVIDERS".equals(e.get("layer").asText())) {
                dividers.add(e.get("id").asText());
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
        // BR-90: a second distinct primary in the same zone is rejected.
        call(post("/api/design/designs/" + designId + "/zones/" + z1 + "/placements"), "designer",
                at(zones.get(0), OTHER_PROFILE, "PRIMARY"))
                .andExpect(status().isUnprocessableEntity());
        design = ok(post("/api/design/designs/" + designId + "/zones/" + z2 + "/placements"), "designer",
                at(zones.get(1), OPTION, "OPTION"));

        // Invalid Reference BOM: OPTION only, no primary → rejected (BR-100).
        call(put("/api/design/designs/" + designId + "/reference-bom"), "designer", Map.of("lines", List.of(
                bomLine(1, layoutId, null, OPTION, "OPTION", 2, "PCS", null))))
                .andExpect(status().isUnprocessableEntity());

        ok(put("/api/design/designs/" + designId + "/reference-bom"), "designer", Map.of("lines", List.of(
                bomLine(1, layoutId, z1, PRIMARY, "PRIMARY", 24, "PCS", null),
                bomLine(2, layoutId, z1, OPTION, "OPTION", 2, "PCS", 1),
                bomLine(3, layoutId, z1, ADD_ON, "ADD_ON", 1, "PCS", 1),
                bomLine(4, layoutId, null, ADHESIVE, null, 6, "TUBE", null))));

        design = ok(post("/api/design/designs/" + designId + "/publish"), "designer", null);
        assertThat(design.get("status").asText()).isEqualTo("PUBLISHED");
        String publication = design.get("publicationReference").asText();
        assertThat(publication).isEqualTo(designId + "-P1");
        // Published designs are not editable.
        call(put("/api/design/designs/" + designId), "designer", Map.of("name", "x"))
                .andExpect(status().isConflict());

        JsonNode library = ok(get("/api/design/library/published"), "consultant", null);
        assertThat(library.toString()).contains(designId);

        // --- Project Truth
        JsonNode project = ok(post("/api/project/projects"), "consultant", Map.of("designId", designId,
                "name", "Sharma residence", "siteName", "Flat 4B", "siteAddress", "Pune", "copyReferenceBom", true));
        String projectId = project.get("configurationDesignId").asText();
        assertThat(projectId).startsWith("PRJ-");
        assertThat(project.get("sourcePublicationReference").asText()).isEqualTo(publication);
        assertThat(project.get("actualBomState").asText()).isEqualTo("PREPARED");
        assertThat(project.get("actualBom")).hasSize(4);

        // TPS cannot be generated before protection (AC-04).
        call(post("/api/project/projects/" + projectId + "/tps"), "consultant", null).andExpect(status().isConflict());

        // Variant swap within the same profile is allowed; a different profile is not.
        JsonNode placement = project.get("layouts").get(0).get("zones").get(0).get("placements").get(0);
        long placementId = placement.get("placementId").asLong();
        call(put("/api/project/projects/" + projectId + "/placements/" + placementId), "consultant",
                Map.of("skuId", OTHER_PROFILE, "xMm", 2800, "yMm", 700)).andExpect(status().isUnprocessableEntity());
        ok(put("/api/project/projects/" + projectId + "/placements/" + placementId), "consultant",
                Map.of("skuId", PRIMARY_ALT, "xMm", 2850, "yMm", 700));

        ok(put("/api/project/projects/" + projectId + "/layouts/" + layoutId + "/dimensions"), "consultant",
                Map.of("actualWidthMm", 3980, "actualHeightMm", 2790));
        project = ok(post("/api/project/projects/" + projectId + "/adaptations"), "consultant",
                Map.of("sourceLayoutId", layoutId, "category", "OBSTRUCTION", "description", "Switchboard at 1200 mm"));
        assertThat(project.get("adaptations")).hasSize(1);

        ok(put("/api/project/projects/" + projectId + "/actual-bom"), "consultant", Map.of("lines", List.of(
                projectLine(1, layoutId, z1, PRIMARY_ALT, "PRIMARY", 26, "PCS", null),
                projectLine(2, layoutId, z1, OPTION, "OPTION", 2, "PCS", 1),
                projectLine(4, layoutId, null, ADHESIVE, null, 7, "TUBE", null))));
        JsonNode variance = ok(get("/api/project/projects/" + projectId + "/actual-bom/variance"), "consultant", null);
        assertThat(variance.get("lines").size()).isGreaterThanOrEqualTo(4);

        call(post("/api/project/projects/" + projectId + "/actual-bom/approve"), "consultant", null)
                .andExpect(status().isConflict());
        ok(post("/api/project/projects/" + projectId + "/actual-bom/validate"), "consultant", null);
        // Edits are locked outside PREPARED.
        call(post("/api/project/projects/" + projectId + "/adaptations"), "consultant",
                Map.of("category", "OTHER", "description", "x")).andExpect(status().isConflict());
        ok(post("/api/project/projects/" + projectId + "/actual-bom/approve"), "consultant", null);
        project = ok(post("/api/project/projects/" + projectId + "/actual-bom/protect"), "consultant", null);
        assertThat(project.get("actualBomState").asText()).isEqualTo("PROTECTED");
        assertThat(project.get("protectionReference").asText()).startsWith("PROT-" + projectId);
        call(post("/api/project/projects/" + projectId + "/actual-bom/reopen"), "consultant", null)
                .andExpect(status().isConflict());

        // --- TPS
        JsonNode tps = ok(post("/api/project/projects/" + projectId + "/tps"), "consultant", null);
        String documentId = tps.get("documentId").asText();
        assertThat(documentId).startsWith("TPS-");
        assertThat(tps.get("title").asText()).contains("NOT A COMMERCIAL QUOTATION");
        byte[] pdf = mvc.perform(get("/api/project/projects/" + projectId + "/tps/" + documentId + "/content")
                        .with(httpBasic("consultant", "consultant-pw")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");

        // The source design is untouched by project work (AC-03).
        JsonNode source = ok(get("/api/design/designs/" + designId), "designer", null);
        assertThat(source.get("layouts").get(0).get("zones").get(0).get("placements").get(0).get("skuId").asText())
                .isEqualTo(PRIMARY);
        assertThat(source.get("referenceBom")).hasSize(4);

        // Unpublishing frees the design for edits; the project keeps its snapshot.
        ok(post("/api/design/designs/" + designId + "/unpublish"), "designer", null);
        project = ok(get("/api/project/projects/" + projectId), "consultant", null);
        assertThat(project.get("sourceStillPublished").asBoolean()).isFalse();
        assertThat(project.get("tpsDocuments")).hasSize(1);
        ok(delete("/api/design/designs/" + designId + "/placements/"
                + source.get("layouts").get(0).get("zones").get(1).get("placements").get(0).get("placementId").asLong()),
                "designer", null);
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
