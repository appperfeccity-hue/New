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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY;
import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY_ALT;
import static com.perfeccity.wallcraft.integration.FlowFixtures.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/** Build plan step 1: a publication reference always means the same content, and existing projects keep reading it. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfiguration.class)
class PublishedDesignStaysFixedIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;

    private FlowFixtures fx;
    private FlowFixtures.Published source;
    private String base;

    @BeforeEach
    void setUp() throws Exception {
        fx = new FlowFixtures(mvc, json);
        source = fx.publishedDesign();
        base = "/api/design/designs/" + source.designId();
    }

    // ------------------------------------------------------------------ withdrawn designs stay locked

    @Test
    void everyEditOfAWithdrawnDesignIsRefusedAndChangesNothing() throws Exception {
        withdraw();
        String before = content(design(base));
        long placementId = design(base).get("layouts").get(0).get("zones").get(0).get("placements").get(0)
                .get("placementId").asLong();
        String layout = base + "/layouts/" + source.layoutId();
        Map<String, Object> placement = Map.of("skuId", PRIMARY_ALT, "classification", "PRIMARY");

        assertLocked(fx.call(put(base), "designer", Map.of("name", "Changed")));
        assertLocked(fx.call(put(layout), "designer",
                Map.of("widthMm", 5000, "heightMm", 2800, "confirmReset", true)));
        assertLocked(fx.call(post(layout + "/geometry"), "designer",
                Map.of("entityIds", List.of(), "originX", 0, "originY", 0, "confirmReset", true)));
        assertLocked(mvc.perform(multipart(layout + "/dxf")
                .file(new MockMultipartFile("file", "other.dxf", "application/dxf", new byte[]{1}))
                .with(httpBasic("designer", "designer-pw"))).andReturn());
        assertLocked(fx.call(post(base + "/zones/" + source.firstZoneId() + "/placements"), "designer", placement));
        assertLocked(fx.call(put(base + "/placements/" + placementId), "designer", placement));
        assertLocked(fx.call(delete(base + "/placements/" + placementId), "designer", null));
        assertLocked(fx.call(put(base + "/reference-bom"), "designer", Map.of("lines", List.of(
                line(1, source.layoutId(), source.firstZoneId(), PRIMARY, "PRIMARY", 99, "PCS", null, false)))));
        assertLocked(fx.call(put(base + "/facts"), "designer", Map.of("wallPurpose", "STUDY")));
        assertLocked(fx.call(put(layout + "/wall"), "designer",
                Map.of("wallWidthMm", 9000, "wallHeightMm", 9000, "xMm", 0, "yMm", 0)));
        assertLocked(fx.call(put(base + "/zones/" + source.firstZoneId() + "/limits"), "designer",
                Map.of("minWidthMm", 1, "maxWidthMm", 9000, "minHeightMm", 1, "maxHeightMm", 9000)));
        assertLocked(fx.call(put(base + "/placements/" + placementId + "/colours"), "designer",
                Map.of("skuIds", List.of(PRIMARY_ALT))));
        assertLocked(fx.call(post(layout + "/wall-items"), "designer",
                Map.of("skuId", "FUR-SHELF-S600-WAL", "xMm", 0, "yMm", 0, "required", true)));
        assertConflict(fx.call(delete(base), "designer", null), "DESIGN_WAS_PUBLISHED");

        assertThat(content(design(base))).isEqualTo(before);
    }

    @Test
    void offeringAWithdrawnDesignAgainKeepsTheSamePublication() throws Exception {
        JsonNode first = design(base);
        withdraw();
        JsonNode again = fx.ok(post(base + "/publish"), "designer", null);

        assertThat(again.get("status").asText()).isEqualTo("PUBLISHED");
        assertThat(again.get("publicationReference").asText()).isEqualTo(source.designId() + "-P1");
        assertThat(again.get("publicationCount").asInt()).isEqualTo(1);
        assertThat(again.get("publishedAt")).isEqualTo(first.get("publishedAt"));
        assertThat(content(again)).isEqualTo(content(first));
        fx.preparedProject("consultant", source);
    }

    // ------------------------------------------------------------------ existing and new projects

    @Test
    void anExistingProjectStillCopiesAndComparesTheReferenceBomAfterWithdrawal() throws Exception {
        String project = "/api/project/projects/" + fx.preparedProject("consultant", source);
        JsonNode varianceBefore = fx.ok(get(project + "/actual-bom/variance"), "consultant", null);
        withdraw();

        JsonNode p = fx.ok(get(project), "consultant", null);
        assertThat(p.get("sourceStillPublished").asBoolean()).isFalse();
        assertThat(p.get("sourceReferenceBomAvailable").asBoolean()).isTrue();
        assertThat(fx.ok(get(project + "/actual-bom/variance"), "consultant", null)).isEqualTo(varianceBefore);
        fx.ok(post(project + "/actual-bom/copy-reference"), "consultant", null);
        assertThat(fx.ok(get(project), "consultant", null).get("actualBom")).isEqualTo(p.get("actualBom"));
    }

    @Test
    void publishingAChangedCopyLeavesAnExistingProjectAsItWas() throws Exception {
        String project = "/api/project/projects/" + fx.preparedProject("consultant", source);
        JsonNode before = fx.ok(get(project), "consultant", null);
        JsonNode varianceBefore = fx.ok(get(project + "/actual-bom/variance"), "consultant", null);
        JsonNode original = design(base);

        JsonNode copy = fx.ok(post(base + "/copy"), "designer", null);
        String copyBase = "/api/design/designs/" + copy.get("designId").asText();
        long placement = copy.get("layouts").get(0).get("zones").get(0).get("placements").get(0).get("placementId").asLong();
        fx.ok(put(copyBase + "/placements/" + placement), "designer",
                Map.of("skuId", PRIMARY_ALT, "classification", "PRIMARY"));
        JsonNode published = fx.ok(post(copyBase + "/publish"), "designer", null);
        assertThat(published.get("publicationReference")).isNotEqualTo(original.get("publicationReference"));
        assertThat(content(published)).as("the copy differs from the original").isNotEqualTo(content(original));

        assertThat(design(base)).isEqualTo(original);
        JsonNode after = fx.ok(get(project), "consultant", null);
        assertThat(after).isEqualTo(before);
        assertThat(after.get("sourcePublicationReference")).isEqualTo(original.get("publicationReference"));
        assertThat(fx.ok(get(project + "/actual-bom/variance"), "consultant", null)).isEqualTo(varianceBefore);
        fx.ok(post(project + "/actual-bom/copy-reference"), "consultant", null);
        assertThat(fx.ok(get(project), "consultant", null).get("actualBom")).isEqualTo(before.get("actualBom"));
    }

    @Test
    void aNewProjectCannotStartFromAWithdrawnDesign() throws Exception {
        withdraw();
        MvcResult r = fx.call(post("/api/project/projects"), "consultant", FlowFixtures.projectRequest(
                source.designId(), false));
        assertThat(r.getResponse().getStatus()).isEqualTo(422);
        assertThat(body(r).get("code").asText()).isEqualTo("DESIGN_NOT_PUBLISHED");
    }

    // ------------------------------------------------------------------ copy as new design

    @Test
    void theCopyIsACompleteDraftWithItsOwnCodeAndTheOriginalIsUnchanged() throws Exception {
        String original = design(base).toString();
        JsonNode copy = fx.ok(post(base + "/copy"), "designer", null);
        String copyBase = "/api/design/designs/" + copy.get("designId").asText();

        assertThat(copy.get("designId").asText()).isNotEqualTo(source.designId());
        assertThat(copy.get("name").asText()).isEqualTo("Fixture wall (copy)");
        assertThat(copy.get("status").asText()).isEqualTo("DRAFT");
        assertThat(copy.get("publicationReference").isNull()).isTrue();
        assertThat(copy.get("publicationBlockers")).isEmpty();
        assertThat(content(copy)).isEqualTo(content(design(base)));

        // The copy has its own rows and its own DXF file: changing it leaves the original as it was.
        long copyLayout = copy.get("layouts").get(0).get("layoutId").asLong();
        assertThat(copyLayout).isNotEqualTo(source.layoutId());
        assertThat(fx.ok(get(copyBase + "/layouts/" + copyLayout + "/dxf"), "designer", null))
                .isEqualTo(fx.ok(get(base + "/layouts/" + source.layoutId() + "/dxf"), "designer", null));
        long copyPlacement = copy.get("layouts").get(0).get("zones").get(0).get("placements").get(0)
                .get("placementId").asLong();
        fx.ok(put(copyBase + "/placements/" + copyPlacement), "designer",
                Map.of("skuId", PRIMARY_ALT, "classification", "PRIMARY"));
        assertThat(design(base).toString()).isEqualTo(original);

        JsonNode published = fx.ok(post(copyBase + "/publish"), "designer", null);
        assertThat(published.get("publicationReference").asText())
                .isEqualTo(copy.get("designId").asText() + "-P1");
    }

    @Test
    void aWithdrawnDesignCanBeCopiedAndAnIncompleteCopyIsNotPublished() throws Exception {
        withdraw();
        JsonNode copy = fx.ok(post(base + "/copy"), "designer", Map.of("name", "Second version"));
        assertThat(copy.get("name").asText()).isEqualTo("Second version");
        String copyBase = "/api/design/designs/" + copy.get("designId").asText();
        long placementId = copy.get("layouts").get(0).get("zones").get(0).get("placements").get(0)
                .get("placementId").asLong();
        fx.ok(delete(copyBase + "/placements/" + placementId), "designer", null);

        MvcResult r = fx.call(post(copyBase + "/publish"), "designer", null);
        assertThat(r.getResponse().getStatus()).isEqualTo(422);
        assertThat(body(r).get("code").asText()).isEqualTo("PUBLICATION_BLOCKED");
    }

    @Test
    void draftsAreNotCopiedAndConsultantsCannotCopy() throws Exception {
        FlowFixtures.Published draft = fx.publishableDraft();
        assertConflict(fx.call(post("/api/design/designs/" + draft.designId() + "/copy"), "designer", null),
                "NOT_PUBLISHED");
        assertThat(fx.call(post(base + "/copy"), "consultant", null).getResponse().getStatus()).isEqualTo(403);
    }

    // ------------------------------------------------------------------ designs withdrawn before this change

    @Test
    void contentThatCannotBeVerifiedIsNeitherServedNorOfferedAgainButCanBeCopied() throws Exception {
        String project = "/api/project/projects/" + fx.preparedProject("consultant", source);
        withdraw();
        // The state V7 gives every design that was already withdrawn when it ran.
        jdbc.update("UPDATE design.design_template SET publication_content_verified = FALSE WHERE design_id = ?",
                source.designId());

        assertThat(fx.ok(get(project), "consultant", null).get("sourceReferenceBomAvailable").asBoolean()).isFalse();
        assertConflict(fx.call(get(project + "/actual-bom/variance"), "consultant", null), "SOURCE_UNAVAILABLE");
        MvcResult r = fx.call(post(base + "/publish"), "designer", null);
        assertThat(r.getResponse().getStatus()).isEqualTo(422);
        assertThat(body(r).get("code").asText()).isEqualTo("PUBLICATION_BLOCKED");
        assertThat(fx.ok(post(base + "/copy"), "designer", null).get("publicationBlockers")).isEmpty();
    }

    // ------------------------------------------------------------------ helpers

    private void withdraw() throws Exception {
        JsonNode d = fx.ok(post(base + "/unpublish"), "designer", null);
        assertThat(d.get("status").asText()).isEqualTo("UNPUBLISHED");
    }

    private JsonNode design(String path) throws Exception {
        return fx.ok(get(path), "designer", null);
    }

    private JsonNode body(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    private void assertLocked(MvcResult r) throws Exception {
        assertConflict(r, "DESIGN_PUBLISHED");
    }

    private void assertConflict(MvcResult r, String code) throws Exception {
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(409);
        assertThat(body(r).get("code").asText()).isEqualTo(code);
    }

    /** Layouts, zones, placements and Reference BOM with row ids replaced by their order, so copies can be compared. */
    private static String content(JsonNode design) {
        Map<String, String> ids = new LinkedHashMap<>();
        for (JsonNode l : design.get("layouts")) {
            ids.put("L" + l.get("layoutId").asText(), "layout-" + l.get("label").asText());
            for (JsonNode z : l.get("zones")) {
                ids.put("Z" + z.get("zoneId").asText(), l.get("label").asText() + "-" + z.get("label").asText());
            }
        }
        StringBuilder out = new StringBuilder(design.get("wallType").asText()).append(design.get("wallPurpose"))
                .append(design.get("room")).append(design.get("lightingType")).append('\n');
        for (JsonNode l : design.get("layouts")) {
            out.append(ids.get("L" + l.get("layoutId").asText())).append(' ').append(l.get("widthMm")).append('x')
                    .append(l.get("heightMm")).append(' ').append(l.get("geometryStatus")).append(' ')
                    .append(l.get("dxfFileName")).append(' ').append(l.get("geometryStats")).append(l.get("wall")).append('\n');
            for (JsonNode z : l.get("zones")) {
                out.append(ids.get("Z" + z.get("zoneId").asText())).append(' ').append(z.get("areaMm2")).append(' ')
                        .append(z.get("polygon")).append(z.get("limits")).append('\n');
                for (JsonNode p : z.get("placements")) {
                    out.append(p.get("skuId")).append(p.get("classification")).append(p.get("xMm")).append(',')
                            .append(p.get("yMm")).append(p.get("notes")).append(p.get("offeredColours")).append('\n');
                }
            }
        }
        for (JsonNode b : design.get("referenceBom")) {
            out.append(b.get("lineNo")).append(' ').append(ids.get("L" + b.get("layoutId").asText())).append(' ')
                    .append(ids.get("Z" + b.get("zoneId").asText())).append(' ').append(b.get("skuId"))
                    .append(b.get("classification")).append(b.get("quantity")).append(b.get("unit"))
                    .append(b.get("primaryAnchorLineNo")).append(b.get("notes")).append('\n');
        }
        return out.toString();
    }
}
