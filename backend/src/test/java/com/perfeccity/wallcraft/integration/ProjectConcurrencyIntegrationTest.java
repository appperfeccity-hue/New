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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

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
import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY;
import static com.perfeccity.wallcraft.integration.FlowFixtures.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * R-01 regression: an edit that checked "PREPARED" must not be able to write after the project was validated,
 * approved and protected. The interleaving is forced deterministically: a separate database session holds an
 * EXCLUSIVE lock on the table the edit writes to, so the edit stops after its state check and before its write,
 * while validate, approve and protect are sent. Before the fix those three succeed and the edit then writes into the
 * protected project; with the project row lock they wait for the edit, then validate what it saved.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfiguration.class)
class ProjectConcurrencyIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    DataSource dataSource;
    @Autowired
    JdbcTemplate jdbc;

    private FlowFixtures fx;
    private FlowFixtures.Published design;

    @BeforeEach
    void setUp() throws Exception {
        fx = new FlowFixtures(mvc, json);
        design = fx.publishedDesign();
    }

    @Test
    void actualBomSaveRacingTheLifecycleCannotChangeAProtectedBom() throws Exception {
        String id = fx.preparedProject("consultant", design);
        assertEditCannotLandAfterProtection(id, "project.actual_bom_line",
                () -> fx.call(put("/api/project/projects/" + id + "/actual-bom"), "consultant", Map.of("lines", List.of(
                        line(1, design.layoutId(), design.firstZoneId(), PRIMARY, "PRIMARY", 999, "PCS", null, true),
                        line(3, design.layoutId(), null, ADHESIVE, null, 99, "TUBE", null, true),
                        FlowFixtures.otherPanels(design, true).get(0), FlowFixtures.otherPanels(design, true).get(1)))));
    }

    @Test
    void siteAdaptationRacingTheLifecycleCannotChangeAProtectedProject() throws Exception {
        String id = fx.preparedProject("consultant", design);
        assertEditCannotLandAfterProtection(id, "project.site_adaptation",
                () -> fx.call(post("/api/project/projects/" + id + "/adaptations"), "consultant",
                        Map.of("sourceLayoutId", design.layoutId(), "category", "OTHER", "description", "late edit")));
    }

    private void assertEditCannotLandAfterProtection(String id, String table, Callable<MvcResult> edit) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        MvcResult editResult;
        List<MvcResult> lifecycle;
        try (Connection blocker = dataSource.getConnection()) {
            blocker.setAutoCommit(false);
            try (Statement s = blocker.createStatement()) {
                s.execute("LOCK TABLE " + table + " IN EXCLUSIVE MODE");
            }
            int waitingBefore = waitingOnLocks();
            Future<MvcResult> editFuture = pool.submit(edit);
            await(() -> waitingOnLocks() > waitingBefore, "the edit to block on the table lock");
            Future<List<MvcResult>> lifecycleFuture = pool.submit(() -> {
                List<MvcResult> results = new ArrayList<>();
                for (String step : List.of("validate", "approve", "protect")) {
                    results.add(fx.call(post("/api/project/projects/" + id + "/actual-bom/" + step), "consultant",
                            "protect".equals(step) ? FlowFixtures.confirmation("APPR-" + id + "-1") : null));
                }
                return results;
            });
            // Fixed code: validate waits for the edit's row lock. Defective code: the lifecycle completes at once.
            await(() -> lifecycleFuture.isDone() || waitingOnLocks() > waitingBefore + 1,
                    "the lifecycle to finish or to wait for the edit");
            blocker.commit();
            editResult = editFuture.get(60, TimeUnit.SECONDS);
            lifecycle = lifecycleFuture.get(60, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }

        for (MvcResult step : lifecycle) {
            assertThat(step.getResponse().getStatus()).as(step.getResponse().getContentAsString()).isEqualTo(200);
        }
        assertThat(editResult.getResponse().getStatus()).as(editResult.getResponse().getContentAsString())
                .isIn(200, 409);

        JsonNode atProtection = json.readTree(lifecycle.get(2).getResponse().getContentAsString());
        JsonNode now = fx.ok(get("/api/project/projects/" + id), "consultant", null);
        assertThat(now.get("actualBomState").asText()).isEqualTo("PROTECTED");
        // The protected project is exactly what protection saw: nothing was written afterwards.
        assertThat(protectedContent(now)).isEqualTo(protectedContent(atProtection));

        // Any later edit is refused and changes nothing.
        MvcResult late = edit.call();
        assertThat(late.getResponse().getStatus()).isEqualTo(409);
        assertThat(protectedContent(fx.ok(get("/api/project/projects/" + id), "consultant", null)))
                .isEqualTo(protectedContent(atProtection));
    }

    /**
     * The project content protection covers: state, protection reference, Actual BOM, layouts (dimensions and
     * placements) and site adaptations. Timestamps are left out because the protect response carries the in-memory
     * value (nanoseconds) and a later read the stored one (microseconds).
     */
    private JsonNode protectedContent(JsonNode detail) {
        var out = json.createObjectNode();
        for (String f : List.of("actualBomState", "protectionReference", "actualBom", "layouts", "adaptations")) {
            out.set(f, detail.get(f));
        }
        return out;
    }

    /** Sessions of this database currently waiting for a lock. */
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
