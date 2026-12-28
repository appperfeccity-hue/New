package com.perfeccity.wallcraft.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static com.perfeccity.wallcraft.integration.FlowFixtures.OPTION;
import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY;
import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY_ALT;
import static com.perfeccity.wallcraft.integration.FlowFixtures.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/** Build plan step 2: Product Role with its lock, explicit colour links and clearances. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfiguration.class)
class ProductFactsIntegrationTest {

    private static final String TRIM = "ACC-TRIM-T10-BLK";
    private static final String SHELF = "FUR-SHELF-S600-WAL";
    private static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PostgreSQLContainer<?> postgres;

    private FlowFixtures fx;

    @BeforeEach
    void setUp() {
        fx = new FlowFixtures(mvc, json);
    }

    // ------------------------------------------------------------------ Product Role

    @Test
    void aRoleIsNeverAssignedByTheSystemAndIsRequiredForPrimaryUse() throws Exception {
        String sku = newSku("PRIMARY");
        assertThat(spec(sku).get("primaryRole").isNull()).isTrue();

        FlowFixtures.Published d = fx.publishableDraft();
        String base = "/api/design/designs/" + d.designId();
        long placement = firstPlacement(base);
        MvcResult r = fx.call(put(base + "/placements/" + placement), "designer",
                Map.of("skuId", sku, "classification", "PRIMARY"));
        assertRejected(r, 422, "PLACEMENT_INVALID", "has no Product Role");
        r = fx.call(put(base + "/reference-bom"), "designer", Map.of("lines", List.of(
                line(1, d.layoutId(), d.firstZoneId(), sku, "PRIMARY", 1, "PCS", null, false))));
        assertRejected(r, 422, "REFERENCE_BOM_INVALID", "has no Product Role");

        // A draft from before roles existed keeps its placement, but cannot be published until Admin assigns the role.
        jdbc.update("UPDATE design.placement SET sku_id = ? WHERE placement_id = ?", sku, placement);
        String other = newSku("PRIMARY");
        save(other, "primaryRole", "PANEL");
        jdbc.update("UPDATE design.reference_bom_line SET sku_id = ? WHERE design_id = ? AND line_no = 1", other,
                d.designId());
        assertRejected(fx.call(post(base + "/publish"), "designer", null), 422, "PUBLICATION_BLOCKED",
                "has no Product Role");
        assertThat(view(other).get("roleLocked").asBoolean()).as("a refused publication locks nothing").isFalse();

        assertThat(save(sku, "primaryRole", "PANEL").getResponse().getStatus()).isEqualTo(200);
        fx.ok(post(base + "/publish"), "designer", null);
        assertThat(view(other).get("roleLocked").asBoolean()).as("Reference BOM use locks the role").isTrue();
    }

    @Test
    void aZoneAcceptsOnePanelAndATrimButNotTwoPanelsOrATrimAlone() throws Exception {
        FlowFixtures.Published d = fx.publishableDraft();
        String base = "/api/design/designs/" + d.designId();
        String zone = base + "/zones/" + d.firstZoneId() + "/placements";
        fx.ok(post(zone), "designer", Map.of("skuId", TRIM, "classification", "PRIMARY"));
        assertRejected(fx.call(post(zone), "designer", Map.of("skuId", PRIMARY_ALT, "classification", "PRIMARY")), 422,
                "PLACEMENT_INVALID", "BR-90");

        long panel = firstPlacement(base);
        fx.ok(delete(base + "/placements/" + panel),
                "designer", null);
        assertRejected(fx.call(post(base + "/publish"), "designer", null), 422, "PUBLICATION_BLOCKED",
                "has no Primary placement");
        fx.ok(post(zone), "designer", Map.of("skuId", PRIMARY, "classification", "PRIMARY"));
        fx.ok(post(base + "/publish"), "designer", null);
    }

    @Test
    void bothBomsApplyTheSameTrimRules() throws Exception {
        FlowFixtures.Published d = fx.publishableDraft();
        FlowFixtures.Published published = fx.publishedDesign();
        String project = fx.preparedProject("consultant", published);
        String ref = "/api/design/designs/" + d.designId() + "/reference-bom";
        String act = "/api/project/projects/" + project + "/actual-bom";
        for (boolean actual : new boolean[]{false, true}) {
            FlowFixtures.Published x = actual ? published : d;
            String url = actual ? act : ref;
            String user = actual ? "consultant" : "designer";
            Map<String, Object> panel = line(1, x.layoutId(), x.firstZoneId(), PRIMARY, "PRIMARY", 24, "PCS", null, actual);
            Map<String, Object> free = line(2, x.layoutId(), x.firstZoneId(), TRIM, "PRIMARY", 3, "RM", null, actual);
            Map<String, Object> trim = line(2, x.layoutId(), x.firstZoneId(), TRIM, "PRIMARY", 3, "RM", 1, actual);
            Map<String, Object> light = line(3, x.layoutId(), x.firstZoneId(), OPTION, "OPTION", 1, "SET", 2, actual);
            String code = actual ? "ACTUAL_BOM_INVALID" : "REFERENCE_BOM_INVALID";
            assertRejected(fx.call(put(url), user, Map.of("lines", List.of(panel, free))), 422, code,
                    "must carry the PrimaryAnchorID");
            assertRejected(fx.call(put(url), user, Map.of("lines", List.of(panel, trim, light))), 422, code,
                    "must reference a PRIMARY line of a wall panel");
            fx.ok(put(url), user, Map.of("lines", List.of(panel, trim)));
        }
    }

    @Test
    void publicationLocksTheRoleForGood() throws Exception {
        String sku = newSku("PRIMARY");
        assertThat(save(sku, "primaryRole", "SUPPORTING_PRODUCT").getResponse().getStatus()).isEqualTo(200);
        // Before any published design uses it, Admin may correct the role, or remove PRIMARY and the role together.
        assertThat(save(sku, "primaryRole", "PANEL").getResponse().getStatus()).isEqualTo(200);
        assertThat(view(sku).get("roleLocked").asBoolean()).isFalse();

        FlowFixtures.Published d = fx.publishableDraft();
        String base = "/api/design/designs/" + d.designId();
        fx.ok(put(base + "/placements/" + firstPlacement(base)), "designer",
                Map.of("skuId", sku, "classification", "PRIMARY"));
        fx.ok(post(base + "/publish"), "designer", null);
        assertThat(view(sku).get("roleLocked").asBoolean()).isTrue();
        assertThat(view(OPTION).get("roleLocked").asBoolean()).as("OPTION use locks nothing").isFalse();

        assertRejected(save(sku, "primaryRole", "SUPPORTING_PRODUCT"), 409, "PRODUCT_ROLE_LOCKED", null);
        assertRejected(save(sku, "primaryRole", null), 409, "PRODUCT_ROLE_LOCKED", null);
        ObjectNode noPrimary = request(sku);
        noPrimary.putNull("primaryRole");
        noPrimary.putArray("permittedClassifications").add("ADD_ON");
        assertRejected(fx.call(put("/api/product/skus/" + sku), "admin", noPrimary), 409, "PRODUCT_ROLE_LOCKED", null);
        // Other facts stay editable, and withdrawing the design keeps the lock.
        assertThat(save(sku, "description", "Edited").getResponse().getStatus()).isEqualTo(200);
        fx.ok(post(base + "/unpublish"), "designer", null);
        assertRejected(save(sku, "primaryRole", "SUPPORTING_PRODUCT"), 409, "PRODUCT_ROLE_LOCKED", null);

        // The database refuses it too.
        assertThatThrownBy(() -> jdbc.update("UPDATE product.sku SET primary_role = 'SUPPORTING_PRODUCT' WHERE sku_id = ?",
                sku)).hasMessageContaining("G2-R5");
        assertThatThrownBy(() -> jdbc.update("DELETE FROM product.sku_permitted_classification WHERE sku_id = ?", sku))
                .isInstanceOf(Exception.class);
        assertThatThrownBy(() -> jdbc.update("DELETE FROM product.sku_role_lock WHERE sku_id = ?", sku))
                .hasMessageContaining("permanent");
    }

    @Test
    void theRoleFollowsPrimaryPermission() throws Exception {
        String addOn = newSku("ADD_ON");
        assertRejected(save(addOn, "primaryRole", "PANEL"), 422, "SKU_INVALID", "applies only to a SKU permitted as PRIMARY");
        ObjectNode r = request(addOn);
        r.putArray("permittedClassifications").add("ADD_ON").add("PRIMARY");
        assertRejected(fx.call(put("/api/product/skus/" + addOn), "admin", r), 422, "SKU_INVALID", "G2-R5b");
        r.put("primaryRole", "PANEL");
        fx.ok(put("/api/product/skus/" + addOn), "admin", r);
        assertThatThrownBy(() -> jdbc.update("UPDATE product.sku SET primary_role = 'PANEL' WHERE sku_id = ?", OPTION))
                .hasMessageContaining("G2-R2");
        assertThat(fx.call(put("/api/product/skus/" + addOn), "designer", r).getResponse().getStatus()).isEqualTo(403);
    }

    // ------------------------------------------------------------------ colours of the same product

    @Test
    void coloursAreListedOnlyWhenAdminLinkedThem() throws Exception {
        String a = newSku("PRIMARY", "Teak");
        String b = newSku("PRIMARY", "Ash");
        // Same family, category and profile, and a similar name, but not linked.
        assertThat(colours(a)).containsExactly(a);
        assertThat(save(b, "colourOfSkuId", a).getResponse().getStatus()).isEqualTo(200);
        assertThat(colours(a)).containsExactlyInAnyOrder(a, b);
        assertThat(colours(b)).containsExactlyInAnyOrder(a, b);

        String c = newSku("PRIMARY", "Ash");
        assertRejected(save(c, "colourOfSkuId", a), 422, "SKU_INVALID", "already used by " + b);
        assertRejected(save(c, "colourOfSkuId", b), 422, "SKU_INVALID", "is itself a colour of");
        assertRejected(save(a, "colourOfSkuId", c), 422, "SKU_INVALID", "is the main SKU");
        assertRejected(save(a, "colourOfSkuId", a), 422, "SKU_INVALID", "colour of itself");
        assertRejected(save(c, "colourOfSkuId", "NO-SUCH-SKU-X"), 422, "SKU_INVALID", "does not exist");
    }

    @Test
    void differentProductsCannotBeLinkedAndLinkedOnesCannotDriftApart() throws Exception {
        String a = newSku("PRIMARY", "Teak");
        String b = newSku("PRIMARY", "Ash");
        assertThat(save(b, "thicknessMm", 9).getResponse().getStatus()).isEqualTo(200);
        assertRejected(save(b, "colourOfSkuId", a), 422, "SKU_INVALID", "different thickness");
        assertThat(save(b, "thicknessMm", 22).getResponse().getStatus()).isEqualTo(200);
        assertThat(save(b, "colourOfSkuId", a).getResponse().getStatus()).isEqualTo(200);
        assertRejected(save(b, "thicknessMm", 9), 422, "SKU_INVALID", "different thickness");
        assertRejected(save(a, "thicknessMm", 9), 422, "SKU_INVALID", "different thickness");
        // Assigning the role to one colour after the other is possible while they are linked.
        assertThat(save(a, "primaryRole", "PANEL").getResponse().getStatus()).isEqualTo(200);
        assertRejected(save(b, "primaryRole", "SUPPORTING_PRODUCT"), 422, "SKU_INVALID", "different Product Role");
        assertThat(save(b, "primaryRole", "PANEL").getResponse().getStatus()).isEqualTo(200);
    }

    // ------------------------------------------------------------------ clearance

    @Test
    void anAddOnIsPublishedOnlyWithARecordedClearance() throws Exception {
        String cabinet = newSku("ADD_ON");
        FlowFixtures.Published d = fx.publishableDraft();
        String base = "/api/design/designs/" + d.designId();
        fx.ok(post(base + "/layouts/" + d.layoutId() + "/wall-items"), "designer",
                Map.of("skuId", cabinet, "xMm", 100, "yMm", 0, "required", true, "clearOfFittings", true));
        assertRejected(fx.call(post(base + "/publish"), "designer", null), 422, "PUBLICATION_BLOCKED",
                "has no clearance recorded");

        assertRejected(save(cabinet, "clearance", Map.of("required", true, "frontMm", 450)), 422, "SKU_INVALID",
                "all five sizes");
        assertRejected(save(cabinet, "clearance", sides(0, 0, 0, 0, 0)), 422, "SKU_INVALID", "not needed instead");
        assertRejected(save(cabinet, "clearance", sides(-1, 0, 0, 0, 450)), 422, "SKU_INVALID", "negative");
        assertRejected(save(cabinet, "clearance", Map.of("required", false, "frontMm", 450)), 422, "SKU_INVALID",
                "no clearance size");
        assertThat(save(cabinet, "clearance", sides(0, 0, 50, 0, 450)).getResponse().getStatus()).isEqualTo(200);
        assertThat(spec(cabinet).get("clearance").get("frontMm").asInt()).isEqualTo(450);
        fx.ok(post(base + "/publish"), "designer", null);
        assertThat(spec(SHELF).get("clearance").get("required").asBoolean()).isFalse();
    }

    // ------------------------------------------------------------------ old records and upgrades

    @Test
    void recordsPublishedBeforeRolesStayAsTheyAreButNewBomApprovalFollowsTheRules() throws Exception {
        String old = newSku("PRIMARY");
        FlowFixtures.Published d = fx.publishedDesign();
        // A design published before step 2 with a product that has no role yet.
        jdbc.update("UPDATE design.placement SET sku_id = ? WHERE zone_id = ?", old, d.firstZoneId());
        jdbc.update("UPDATE design.reference_bom_line SET sku_id = ? WHERE design_id = ? AND line_no = 1", old, d.designId());

        assertThat(fx.ok(get("/api/design/library/published"), "consultant", null).toString()).contains(d.designId());
        String project = "/api/project/projects/" + fx.preparedProject("consultant", d);
        assertRejected(fx.call(post(project + "/actual-bom/validate"), "consultant", null), 422, "ACTUAL_BOM_INVALID",
                "has no Product Role");
        assertThat(save(old, "primaryRole", "PANEL").getResponse().getStatus()).isEqualTo(200);
        fx.ok(post(project + "/actual-bom/validate"), "consultant", null);
        fx.ok(post(project + "/actual-bom/approve"), "consultant", null);
    }

    @Test
    void anExistingDevelopmentDatabaseWithSampleDataUpgrades() {
        String[] dev = {"classpath:db/migration", "classpath:db/sampledata"};
        jdbc.execute("CREATE DATABASE upgrade_check");
        DriverManagerDataSource ds = new DriverManagerDataSource(
                postgres.getJdbcUrl().replace("/" + postgres.getDatabaseName(), "/upgrade_check"),
                postgres.getUsername(), postgres.getPassword());
        // The state before steps 1 and 2: V1 to V6 and the V100 sample data.
        Flyway.configure().dataSource(ds).locations(dev).target("6").load().migrate();
        JdbcTemplate db = new JdbcTemplate(ds);
        db.update("INSERT INTO flyway_schema_history (installed_rank, version, description, type, script, checksum, "
                + "installed_by, execution_time, success) SELECT 99, '100', 'product sample data', 'SQL', "
                + "'V100__product_sample_data.sql', ?, 'test', 0, TRUE", checksumOf("100"));
        runScript(ds, "db/sampledata/V100__product_sample_data.sql");

        assertThatThrownBy(() -> Flyway.configure().dataSource(ds).locations(dev).load().migrate())
                .hasMessageContaining("not applied");
        Flyway.configure().dataSource(ds).locations(dev).outOfOrder(true).load().migrate();
        assertThat(db.queryForObject("SELECT primary_role FROM product.sku WHERE sku_id = ?", String.class, PRIMARY))
                .isEqualTo("PANEL");
    }

    // ------------------------------------------------------------------ helpers

    private Integer checksumOf(String version) {
        return jdbc.queryForObject("SELECT checksum FROM flyway_schema_history WHERE version = ?", Integer.class, version);
    }

    private static void runScript(DriverManagerDataSource ds, String path) {
        new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(
                new org.springframework.core.io.ClassPathResource(path)).execute(ds);
    }

    private static Map<String, Object> sides(int left, int right, int above, int below, int front) {
        return Map.of("required", true, "leftMm", left, "rightMm", right, "aboveMm", above, "belowMm", below,
                "frontMm", front);
    }

    private String newSku(String classification) throws Exception {
        return newSku(classification, "Colour " + SEQ.get());
    }

    /** A new SKU through the Admin API, with an identity of its own and no role, link or clearance. */
    private String newSku(String classification, String colour) throws Exception {
        String variant = "T" + SEQ.incrementAndGet();
        fx.ok(post("/api/product/masters/variants"), "admin", Map.of("code", variant, "name", "Test " + variant));
        return fx.ok(post("/api/product/skus"), "admin", Map.ofEntries(Map.entry("familyCode", "WPC"),
                Map.entry("categoryCode", "FLUTED"), Map.entry("profileCode", "P160"), Map.entry("variantCode", variant),
                Map.entry("name", "Step 2 test product"), Map.entry("widthMm", 160), Map.entry("heightMm", 2800),
                Map.entry("thicknessMm", 22), Map.entry("coverageSqm", 0.448), Map.entry("unitOfMeasure", "PCS"),
                Map.entry("material", "WPC"), Map.entry("colourName", colour),
                Map.entry("permittedClassifications", List.of(classification)),
                Map.entry("technicalSpecifications", Map.of("INSTALLATION_METHOD", "ADHESIVE"))))
                .get("specification").get("skuId").asText();
    }

    private JsonNode view(String sku) throws Exception {
        return fx.ok(get("/api/product/skus/" + sku), "admin", null);
    }

    private JsonNode spec(String sku) throws Exception {
        return view(sku).get("specification");
    }

    private ObjectNode request(String sku) throws Exception {
        ObjectNode r = spec(sku).deepCopy();
        r.remove(List.of("skuId", "status"));
        return r;
    }

    private MvcResult save(String sku, String field, Object value) throws Exception {
        ObjectNode r = request(sku);
        r.set(field, json.valueToTree(value));
        return fx.call(put("/api/product/skus/" + sku), "admin", r);
    }

    private List<String> colours(String sku) throws Exception {
        return fx.ok(get("/api/product/skus/" + sku + "/variants"), "designer", null).findValuesAsText("skuId");
    }

    private long firstPlacement(String base) throws Exception {
        return fx.ok(get(base), "designer", null).get("layouts").get(0).get("zones").get(0).get("placements").get(0)
                .get("placementId").asLong();
    }

    private void assertRejected(MvcResult r, int status, String code, String text) throws Exception {
        String content = r.getResponse().getContentAsString();
        assertThat(r.getResponse().getStatus()).as(content).isEqualTo(status);
        assertThat(json.readTree(content).get("code").asText()).isEqualTo(code);
        if (text != null) {
            assertThat(content).contains(text);
        }
    }
}
