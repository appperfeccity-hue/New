package com.perfeccity.wallcraft.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/** Shared HTTP-level set-up for integration tests: a published design and a project prepared from it. */
final class FlowFixtures {

    static final String PRIMARY = "WPC-FLUTED-P160-WAL";
    static final String PRIMARY_ALT = "WPC-FLUTED-P160-OAK";
    static final String OPTION = "LIT-PLIGHT-L01-STD";
    static final String ADHESIVE = "ACC-ADH-A01-STD";

    record Published(String designId, long layoutId, long firstZoneId) {
    }

    private final MockMvc mvc;
    private final ObjectMapper json;

    FlowFixtures(MockMvc mvc, ObjectMapper json) {
        this.mvc = mvc;
        this.json = json;
    }

    /** Sends a request as the given test user (password {@code <user>-pw}) and returns the raw result. */
    MvcResult call(MockHttpServletRequestBuilder req, String user, Object body) throws Exception {
        req = req.with(httpBasic(user, user + "-pw"));
        if (body != null) {
            req = req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        }
        return mvc.perform(req).andReturn();
    }

    JsonNode ok(MockHttpServletRequestBuilder req, String user, Object body) throws Exception {
        MvcResult r = call(req, user, body);
        String content = r.getResponse().getContentAsString();
        assertThat(r.getResponse().getStatus()).as(content).isBetween(200, 299);
        return content.isEmpty() ? null : json.readTree(content);
    }

    /** A published three-Zone design with one Primary per Zone and a valid Reference BOM. */
    Published publishedDesign() throws Exception {
        Published design = publishableDraft();
        ok(post("/api/design/designs/" + design.designId() + "/publish"), "designer", null);
        return design;
    }

    /** The same design as {@link #publishedDesign()}, complete and valid but still a draft. */
    Published publishableDraft() throws Exception {
        JsonNode design = ok(post("/api/design/designs"), "designer", Map.of("name", "Fixture wall", "wallType", "STRAIGHT"));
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
        design = ok(post("/api/design/designs/" + designId + "/layouts/" + layoutId + "/geometry"), "designer",
                Map.of("entityIds", dividers, "originX", 0, "originY", 0, "confirmReset", false));
        JsonNode zones = design.get("layouts").get(0).get("zones");
        String[] skus = {PRIMARY, PRIMARY, PRIMARY_ALT};
        for (int i = 0; i < zones.size(); i++) {
            JsonNode z = zones.get(i);
            ok(post("/api/design/designs/" + designId + "/zones/" + z.get("zoneId").asLong() + "/placements"), "designer",
                    Map.of("skuId", skus[i], "classification", "PRIMARY", "xMm", z.get("centroidX").decimalValue(),
                            "yMm", z.get("centroidY").decimalValue()));
        }
        long z1 = zones.get(0).get("zoneId").asLong();
        ok(put("/api/design/designs/" + designId + "/reference-bom"), "designer", Map.of("lines", List.of(
                line(1, layoutId, z1, PRIMARY, "PRIMARY", 24, "PCS", null, false),
                line(2, layoutId, z1, OPTION, "OPTION", 2, "PCS", 1, false),
                line(3, layoutId, null, ADHESIVE, null, 6, "TUBE", null, false))));
        stateFacts(designId);
        return new Published(designId, layoutId, z1);
    }

    /** States the facts a design needs for publication (step 3A), with every Zone fixed at its drawn size. */
    void stateFacts(String designId) throws Exception {
        String base = "/api/design/designs/" + designId;
        JsonNode d = ok(put(base + "/facts"), "designer",
                Map.of("wallPurpose", "TV_UNIT", "room", "LIVING_ROOM", "lightingType", "PROFILE"));
        for (JsonNode l : d.get("layouts")) {
            ok(put(base + "/layouts/" + l.get("layoutId").asLong() + "/wall"), "designer", Map.of(
                    "wallWidthMm", l.get("widthMm").asInt() + 200, "wallHeightMm", l.get("heightMm").asInt() + 100,
                    "xMm", 100, "yMm", 0));
            for (JsonNode z : l.get("zones")) {
                ok(put(base + "/zones/" + z.get("zoneId").asLong() + "/limits"), "designer", Map.of(
                        "minWidthMm", z.get("drawnWidthMm"), "maxWidthMm", z.get("drawnWidthMm"),
                        "minHeightMm", z.get("drawnHeightMm"), "maxHeightMm", z.get("drawnHeightMm")));
            }
        }
    }

    /** A PREPARED project owned by {@code user}, with the Reference BOM copied and actual dimensions set. */
    String preparedProject(String user, Published design) throws Exception {
        JsonNode p = ok(post("/api/project/projects"), user, Map.of("designId", design.designId(), "name", "Fixture project",
                "siteName", "Site", "siteAddress", "Address", "copyReferenceBom", true));
        String id = p.get("configurationDesignId").asText();
        for (JsonNode l : p.get("layouts")) {
            ok(put("/api/project/projects/" + id + "/layouts/" + l.get("sourceLayoutId").asLong() + "/dimensions"), user,
                    Map.of("actualWidthMm", 3980, "actualHeightMm", 2790));
        }
        return id;
    }

    static Map<String, Object> line(int no, long layoutId, Long zoneId, String sku, String cls, int qty, String unit,
                                    Integer anchor, boolean project) {
        Map<String, Object> m = new HashMap<>();
        m.put("lineNo", no);
        m.put(project ? "sourceLayoutId" : "layoutId", layoutId);
        m.put(project ? "sourceZoneId" : "zoneId", zoneId);
        m.put("skuId", sku);
        m.put("classification", cls);
        m.put("quantity", qty);
        m.put("unit", unit);
        m.put("primaryAnchorLineNo", anchor);
        return m;
    }
}
