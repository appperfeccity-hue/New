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

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static com.perfeccity.wallcraft.integration.FlowFixtures.ADHESIVE;
import static com.perfeccity.wallcraft.integration.FlowFixtures.OPTION;
import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY;
import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY_ALT;
import static com.perfeccity.wallcraft.integration.FlowFixtures.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * DP-1 regression (Phase 3 findings A1–A3): a design edit and a publication of the same design must serialize, so
 * that one validated state is one published state. Each test forces one interleaving deterministically with a table
 * lock held by a separate database session:
 * <ul>
 * <li><b>Edit first</b>: the table the edit writes is locked, so the edit stops after its editability check and
 * before its write, and the publication is sent. Required: the edit commits, then publication validates the edited
 * design (publishing it, or refusing it if the edit made it unpublishable).</li>
 * <li><b>Publication first</b>: a table that publication reads during validation is locked, so the publication stops
 * mid-validation, and the edit is sent. Required: the publication commits and the edit is refused with 409.</li>
 * </ul>
 * In every case the publication state is never reverted and a publication reference is never issued twice.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfiguration.class)
class DesignPublicationConcurrencyIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    DataSource dataSource;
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

    // ------------------------------------------------------------------ Reference BOM

    @Test
    void referenceBomSaveThatStartedFirstIsTheContentThatGetsValidatedAndPublished() throws Exception {
        Race r = race("design.reference_bom_line", "EXCLUSIVE", this::saveEditedBom, this::publish);

        assertStatus(r.first(), 200, "save");
        assertStatus(r.second(), 200, "publish");
        JsonNode now = design();
        assertPublishedOnce(now);
        assertThat(bom(now)).containsExactly("1:" + PRIMARY + ":999.0", "3:" + ADHESIVE + ":99.0");
        // What the publication response showed is what is stored: nothing landed after publication.
        assertThat(content(now)).isEqualTo(content(body(r.second())));

        // A consumer of the publication gets exactly the published content, and it stays that way.
        JsonNode project = fx.ok(post("/api/project/projects"), "consultant", Map.of("designId", draft.designId(),
                "name", "Consumer", "siteName", "S", "siteAddress", "A", "copyReferenceBom", true));
        assertThat(project.get("sourcePublicationReference").asText()).isEqualTo(draft.designId() + "-P1");
        assertThat(projectBom(project)).containsExactly("1:999.0", "3:99.0");
        assertStatus(saveEditedBom(), 409, "late save");
        assertThat(content(design())).isEqualTo(content(now));
        JsonNode reread = fx.ok(get("/api/project/projects/" + project.get("configurationDesignId").asText()),
                "consultant", null);
        assertThat(reread.get("sourceStillPublished").asBoolean()).isTrue();
    }

    @Test
    void referenceBomSaveArrivingDuringPublicationIsRejected() throws Exception {
        JsonNode before = design();
        Race r = race("design.placement", "ACCESS EXCLUSIVE", this::publish, this::saveEditedBom);

        assertStatus(r.first(), 200, "publish");
        assertConflict(r.second(), "DESIGN_PUBLISHED");
        JsonNode now = design();
        assertPublishedOnce(now);
        assertThat(bom(now)).isEqualTo(bom(before));
        assertThat(content(now)).isEqualTo(content(body(r.first())));
    }

    // ------------------------------------------------------------------ placements

    @Test
    void placementCreationThatStartedFirstIsPublishedAndThePublicationIsNotReverted() throws Exception {
        Race r = race("design.placement", "EXCLUSIVE", addOptionToSecondZone(), this::publish);

        assertStatus(r.first(), 201, "add placement");
        assertStatus(r.second(), 200, "publish");
        JsonNode now = design();
        assertPublishedOnce(now);
        assertThat(placements(now, 1)).contains(OPTION + ":OPTION");
        assertThat(content(now)).isEqualTo(content(body(r.second())));

        JsonNode project = fx.ok(post("/api/project/projects"), "consultant", Map.of("designId", draft.designId(),
                "name", "Consumer", "siteName", "S", "siteAddress", "A", "copyReferenceBom", true));
        assertThat(project.get("sourcePublicationReference").asText()).isEqualTo(draft.designId() + "-P1");
        // Publishing again is refused; the reference P1 is never issued a second time.
        assertConflict(publish(), "ALREADY_PUBLISHED");
        assertPublishedOnce(design());
        JsonNode reread = fx.ok(get("/api/project/projects/" + project.get("configurationDesignId").asText()),
                "consultant", null);
        assertThat(reread.get("sourceStillPublished").asBoolean()).isTrue();
    }

    @Test
    void placementCreationArrivingDuringPublicationIsRejected() throws Exception {
        JsonNode before = design();
        Race r = race("design.reference_bom_line", "ACCESS EXCLUSIVE", this::publish, addOptionToSecondZone());

        assertStatus(r.first(), 200, "publish");
        assertConflict(r.second(), "DESIGN_PUBLISHED");
        JsonNode now = design();
        assertPublishedOnce(now);
        assertThat(placements(now, 1)).isEqualTo(placements(before, 1));
    }

    @Test
    void placementDeletionThatStartedFirstIsSeenByPublicationValidation() throws Exception {
        long thirdZonePrimary = design().get("layouts").get(0).get("zones").get(2).get("placements").get(0)
                .get("placementId").asLong();
        Race r = race("design.placement", "EXCLUSIVE",
                () -> fx.call(delete(base + "/placements/" + thirdZonePrimary), "designer", null), this::publish);

        assertStatus(r.first(), 200, "delete placement");
        // The third Zone now has no Primary, so publication validation of the current state must refuse it.
        assertStatus(r.second(), 422, "publish");
        assertThat(body(r.second()).get("code").asText()).isEqualTo("PUBLICATION_BLOCKED");
        JsonNode now = design();
        assertThat(now.get("status").asText()).isEqualTo("DRAFT");
        assertThat(now.get("publicationCount").asInt()).isZero();
        assertThat(now.get("publicationReference").isNull()).isTrue();
        assertThat(placements(now, 2)).isEmpty();
    }

    @Test
    void placementSkuReplacementArrivingDuringPublicationIsRejected() throws Exception {
        JsonNode before = design();
        Race r = race("design.reference_bom_line", "ACCESS EXCLUSIVE", this::publish, replaceFirstZoneSku());

        assertStatus(r.first(), 200, "publish");
        assertConflict(r.second(), "DESIGN_PUBLISHED");
        JsonNode now = design();
        assertPublishedOnce(now);
        assertThat(placements(now, 0)).isEqualTo(placements(before, 0));
    }

    @Test
    void placementSkuReplacementThatStartedFirstIsTheContentThatGetsPublished() throws Exception {
        Race r = race("design.placement", "EXCLUSIVE", replaceFirstZoneSku(), this::publish);

        assertStatus(r.first(), 200, "replace SKU");
        assertStatus(r.second(), 200, "publish");
        JsonNode now = design();
        assertPublishedOnce(now);
        assertThat(placements(now, 0)).containsExactly(PRIMARY_ALT + ":PRIMARY");
        assertThat(content(now)).isEqualTo(content(body(r.second())));
    }

    // ------------------------------------------------------------------ design

    @Test
    void renameArrivingDuringPublicationIsRejected() throws Exception {
        Race r = race("design.reference_bom_line", "ACCESS EXCLUSIVE", this::publish,
                () -> fx.call(put(base), "designer", Map.of("name", "Renamed during publication")));

        assertStatus(r.first(), 200, "publish");
        assertConflict(r.second(), "DESIGN_PUBLISHED");
        JsonNode now = design();
        assertPublishedOnce(now);
        assertThat(now.get("name").asText()).isEqualTo("Fixture wall");
    }

    @Test
    void concurrentPublicationRequestsPublishExactlyOnce() throws Exception {
        Race r = race("design.reference_bom_line", "ACCESS EXCLUSIVE", this::publish, this::publish);

        assertStatus(r.first(), 200, "first publish");
        assertConflict(r.second(), "ALREADY_PUBLISHED");
        assertPublishedOnce(design());

        // The normal lifecycle still issues a new reference for a new publication (never P1 again).
        fx.ok(post(base + "/unpublish"), "designer", null);
        JsonNode republished = body(publish());
        assertThat(republished.get("publicationReference").asText()).isEqualTo(draft.designId() + "-P2");
        assertThat(republished.get("publicationCount").asInt()).isEqualTo(2);
    }

    // ------------------------------------------------------------------ helpers

    private record Race(MvcResult first, MvcResult second) {
    }

    /**
     * Locks {@code table} in {@code mode} from a separate session, starts {@code first} and waits until it is
     * blocked, then starts {@code second} and waits until it has finished or is itself waiting for a lock, and
     * finally releases the table lock.
     */
    private Race race(String table, String mode, Callable<MvcResult> first, Callable<MvcResult> second)
            throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try (Connection blocker = dataSource.getConnection()) {
            blocker.setAutoCommit(false);
            try (Statement s = blocker.createStatement()) {
                s.execute("LOCK TABLE " + table + " IN " + mode + " MODE");
            }
            int waitingBefore = waitingOnLocks();
            Future<MvcResult> f1 = pool.submit(first);
            await(() -> waitingOnLocks() > waitingBefore, "the first request to block on " + table);
            Future<MvcResult> f2 = pool.submit(second);
            await(() -> f2.isDone() || waitingOnLocks() > waitingBefore + 1,
                    "the second request to finish or to wait for a lock");
            blocker.commit();
            return new Race(f1.get(60, TimeUnit.SECONDS), f2.get(60, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    private MvcResult publish() throws Exception {
        return fx.call(post(base + "/publish"), "designer", null);
    }

    private MvcResult saveEditedBom() throws Exception {
        return fx.call(put(base + "/reference-bom"), "designer", Map.of("lines", List.of(
                line(1, draft.layoutId(), draft.firstZoneId(), PRIMARY, "PRIMARY", 999, "PCS", null, false),
                line(3, draft.layoutId(), null, ADHESIVE, null, 99, "TUBE", null, false))));
    }

    /*
     * The edits below resolve their ids from the design before the race starts, so that the racing request is a single
     * write request. A read inside the racing callable could itself block on the held table lock and make the test pass
     * for the wrong reason.
     */
    private Callable<MvcResult> addOptionToSecondZone() throws Exception {
        JsonNode zone = design().get("layouts").get(0).get("zones").get(1);
        Map<String, Object> body = Map.of("skuId", OPTION, "classification", "OPTION",
                "xMm", zone.get("centroidX").decimalValue(), "yMm", zone.get("centroidY").decimalValue());
        String path = base + "/zones/" + zone.get("zoneId").asLong() + "/placements";
        return () -> fx.call(post(path), "designer", body);
    }

    private Callable<MvcResult> replaceFirstZoneSku() throws Exception {
        JsonNode zone = design().get("layouts").get(0).get("zones").get(0);
        long placementId = zone.get("placements").get(0).get("placementId").asLong();
        Map<String, Object> body = Map.of("skuId", PRIMARY_ALT, "classification", "PRIMARY",
                "xMm", zone.get("centroidX").decimalValue(), "yMm", zone.get("centroidY").decimalValue());
        return () -> fx.call(put(base + "/placements/" + placementId), "designer", body);
    }

    private JsonNode design() throws Exception {
        return fx.ok(get(base), "designer", null);
    }

    private JsonNode body(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    /** Status, publication identity and everything published; timestamps excluded. */
    private JsonNode content(JsonNode detail) {
        var out = json.createObjectNode();
        for (String f : List.of("name", "status", "publicationReference", "publicationCount", "layouts", "referenceBom")) {
            out.set(f, detail.get(f));
        }
        return out;
    }

    private void assertPublishedOnce(JsonNode detail) {
        assertThat(detail.get("status").asText()).isEqualTo("PUBLISHED");
        assertThat(detail.get("publicationReference").asText()).isEqualTo(draft.designId() + "-P1");
        assertThat(detail.get("publicationCount").asInt()).isEqualTo(1);
    }

    private static void assertStatus(MvcResult r, int expected, String what) throws Exception {
        assertThat(r.getResponse().getStatus()).as(what + ": " + r.getResponse().getContentAsString())
                .isEqualTo(expected);
    }

    private void assertConflict(MvcResult r, String code) throws Exception {
        assertStatus(r, 409, code);
        assertThat(body(r).get("code").asText()).isEqualTo(code);
    }

    private static List<String> bom(JsonNode detail) {
        List<String> out = new ArrayList<>();
        detail.get("referenceBom").forEach(l -> out.add(l.get("lineNo").asInt() + ":" + l.get("skuId").asText() + ":"
                + l.get("quantity").decimalValue().setScale(1)));
        return out;
    }

    private static List<String> projectBom(JsonNode project) {
        List<String> out = new ArrayList<>();
        project.get("actualBom").forEach(l -> out.add(l.get("lineNo").asInt() + ":"
                + l.get("quantity").decimalValue().setScale(1)));
        return out;
    }

    private static List<String> placements(JsonNode detail, int zoneIndex) {
        List<String> out = new ArrayList<>();
        detail.get("layouts").get(0).get("zones").get(zoneIndex).get("placements")
                .forEach(p -> out.add(p.get("skuId").asText() + ":" + p.get("classification").asText()));
        return out;
    }

    private int waitingOnLocks() {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM pg_stat_activity WHERE datname = current_database()"
                + " AND wait_event_type = 'Lock'", Integer.class);
        return n == null ? 0 : n;
    }

    private static void await(BooleanSupplier condition, String what) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Timed out waiting for " + what);
            }
            Thread.sleep(50);
        }
    }
}
