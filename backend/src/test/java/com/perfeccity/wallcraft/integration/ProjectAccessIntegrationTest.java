package com.perfeccity.wallcraft.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY;
import static com.perfeccity.wallcraft.integration.FlowFixtures.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * N-01 regression, owner decision C-09 option S-A: a project and its TPS documents are accessible only to the
 * Consultant who created it. Every project endpoint is exercised by a second Consultant against the first one's
 * project; each must answer 404 and change nothing. The direct TPS document routes are closed to every role.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfiguration.class)
class ProjectAccessIntegrationTest {

    private static final String OWNER = "consultant";
    private static final String OTHER = "consultant2";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;

    @Test
    void anotherConsultantCannotReadChangeOrDownloadAProject() throws Exception {
        FlowFixtures fx = new FlowFixtures(mvc, json);
        FlowFixtures.Published design = fx.publishedDesign();
        String id = fx.preparedProject(OWNER, design);
        String base = "/api/project/projects/" + id;
        JsonNode detail = fx.ok(post(base + "/adaptations"), OWNER,
                Map.of("sourceLayoutId", design.layoutId(), "category", "OTHER", "description", "owner note"));
        long adaptationId = detail.get("adaptations").get(0).get("id").asLong();
        List<Map<String, Object>> lines = List.of(
                line(1, design.layoutId(), design.firstZoneId(), PRIMARY, "PRIMARY", 5, "PCS", null, true));

        // The other Consultant does not see the project in the list.
        assertThat(fx.ok(get("/api/project/projects"), OTHER, null).toString()).doesNotContain(id);
        assertThat(fx.ok(get("/api/project/projects"), OWNER, null).toString()).contains(id);

        // Every project endpoint, while PREPARED (so a state check could not be what refuses it).
        Map<String, MockHttpServletRequestBuilder> prepared = new LinkedHashMap<>();
        Map<String, Object> bodies = new LinkedHashMap<>();
        add(prepared, bodies, "detail", get(base), null);
        add(prepared, bodies, "update", put(base), Map.of("name", "taken over"));
        add(prepared, bodies, "customer wall", put(base + "/customer-wall"),
                Map.of("wallPurpose", "TV_UNIT", "wallType", "STRAIGHT"));
        add(prepared, bodies, "wall", put(base + "/layouts/" + design.layoutId() + "/wall"),
                Map.of("wallWidthMm", 1000, "wallHeightMm", 1000));
        add(prepared, bodies, "zones", put(base + "/layouts/" + design.layoutId() + "/zones"), Map.of("zones", List.of()));
        long placementId = detail.get("layouts").get(0).get("zones").get(0).get("placements").get(0).get("placementId")
                .asLong();
        add(prepared, bodies, "colour", put(base + "/placements/" + placementId + "/colour"), Map.of("skuId", PRIMARY));
        add(prepared, bodies, "wall item", put(base + "/wall-items/1/included"), Map.of("included", false));
        add(prepared, bodies, "furniture check", put(base + "/furniture-check"), Map.of("checked", true));
        add(prepared, bodies, "add adaptation", post(base + "/adaptations"),
                Map.of("category", "OTHER", "description", "intruder"));
        add(prepared, bodies, "remove adaptation", delete(base + "/adaptations/" + adaptationId), null);
        add(prepared, bodies, "copy reference", post(base + "/actual-bom/copy-reference"), null);
        add(prepared, bodies, "preview", post(base + "/actual-bom/preview"), Map.of("lines", lines));
        add(prepared, bodies, "save", put(base + "/actual-bom"), Map.of("lines", lines));
        add(prepared, bodies, "variance", get(base + "/actual-bom/variance"), null);
        add(prepared, bodies, "validate", post(base + "/actual-bom/validate"), null);
        add(prepared, bodies, "approve", post(base + "/actual-bom/approve"), null);
        add(prepared, bodies, "protect", post(base + "/actual-bom/protect"),
                FlowFixtures.confirmation("APPR-" + id + "-1"));
        add(prepared, bodies, "quotation list", get(base + "/quotation-list"), null);
        add(prepared, bodies, "reopen", post(base + "/actual-bom/reopen"), null);
        add(prepared, bodies, "generate TPS", post(base + "/tps"), null);
        String before = content(fx.ok(get(base), OWNER, null));
        for (var e : prepared.entrySet()) {
            assertNotFound(fx.call(e.getValue(), OTHER, bodies.get(e.getKey())), e.getKey());
        }
        assertThat(content(fx.ok(get(base), OWNER, null))).isEqualTo(before);

        // The owner completes the lifecycle and generates a TPS.
        fx.protect(base, OWNER);
        String documentId = fx.ok(post(base + "/tps"), OWNER, null).get("documentId").asText();
        MvcResult own = fx.call(get(base + "/tps/" + documentId + "/content"), OWNER, null);
        assertThat(own.getResponse().getStatus()).isEqualTo(200);
        assertThat(own.getResponse().getContentAsByteArray()).startsWith("%PDF".getBytes());

        // TPS metadata and content are not reachable by the other Consultant through any route.
        assertNotFound(fx.call(get(base + "/tps/" + documentId + "/content"), OTHER, null), "TPS content");
        assertNotFound(fx.call(post(base + "/tps"), OTHER, null), "generate TPS when protected");
        assertNotFound(fx.call(get(base), OTHER, null), "detail with TPS list");
        for (String user : List.of(OWNER, OTHER)) {
            assertThat(fx.call(get("/api/tps/documents/" + documentId), user, null).getResponse().getStatus())
                    .as("direct TPS metadata as " + user).isEqualTo(403);
            assertThat(fx.call(get("/api/tps/documents/" + documentId + "/content"), user, null).getResponse()
                    .getStatus()).as("direct TPS content as " + user).isEqualTo(403);
        }

        // A project id that does not exist answers exactly like a project of someone else.
        assertNotFound(fx.call(get("/api/project/projects/PRJ-99999"), OTHER, null), "unknown project");
    }

    private static void add(Map<String, MockHttpServletRequestBuilder> requests, Map<String, Object> bodies,
                            String name, MockHttpServletRequestBuilder request, Object body) {
        requests.put(name, request);
        if (body != null) {
            bodies.put(name, body);
        }
    }

    private static void assertNotFound(MvcResult r, String what) throws Exception {
        assertThat(r.getResponse().getStatus()).as(what + ": " + r.getResponse().getContentAsString()).isEqualTo(404);
        assertThat(r.getResponse().getContentAsString()).as(what).doesNotContain("Fixture project", "owner note");
    }

    private static String content(JsonNode detail) {
        StringBuilder sb = new StringBuilder();
        for (String f : List.of("name", "actualBomState", "actualBom", "layouts", "adaptations")) {
            sb.append(f).append('=').append(detail.get(f)).append('\n');
        }
        return sb.toString();
    }
}
