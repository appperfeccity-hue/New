package com.perfeccity.wallcraft.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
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

import static com.perfeccity.wallcraft.integration.FlowFixtures.PRIMARY;
import static com.perfeccity.wallcraft.integration.FlowFixtures.confirmation;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Build plan step 5: approval reference, quotation list, confirmation at protection and a fixed TPS (contracts 4 and 5). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresContainerConfiguration.class)
class QuotationAndProtectionIntegrationTest {

    private static final String USER = "consultant";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;

    private FlowFixtures fx;
    private String id;
    private String project;

    @BeforeEach
    void setUp() throws Exception {
        fx = new FlowFixtures(mvc, json);
        id = fx.preparedProject(USER, fx.publishedDesign());
        project = "/api/project/projects/" + id;
    }

    // ------------------------------------------------------------------ approval reference and quotation list

    @Test
    void everyApprovalHasItsOwnReferenceAndReopeningCancelsTheOldOne() throws Exception {
        assertThat(detail().get("approvalReference").isNull()).isTrue();
        assertThat(approve()).isEqualTo("APPR-" + id + "-1");
        fx.ok(post(project + "/actual-bom/reopen"), USER, null);
        assertThat(detail().get("approvalReference").isNull()).isTrue();
        refused(fx.call(get(project + "/quotation-list"), USER, null), 409, "NOT_APPROVED", "PREPARED");
        assertThat(approve()).isEqualTo("APPR-" + id + "-2");

        // The quotation made from the first approval can no longer lead to protection.
        refused(protect(confirmation("APPR-" + id + "-1")), 422, "CONFIRMATION_REQUIRED", "that quotation is cancelled");
        assertThat(protect(confirmation("APPR-" + id + "-2")).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void twoApprovalsCannotShareAReference() throws Exception {
        String reference = approve();
        String other = fx.preparedProject(USER, fx.publishedDesign());
        assertThatThrownBy(() -> jdbc.update("UPDATE project.project_configuration SET approval_reference = ? "
                + "WHERE configuration_design_id = ?", reference, other)).hasMessageContaining("project_approval_reference_uq");
    }

    @Test
    void theListShowsProductsQuantitiesAndUnitsOfAnApprovedBomWithoutPrices() throws Exception {
        for (String state : List.of("PREPARED", "VALIDATED")) {
            refused(fx.call(get(project + "/quotation-list"), USER, null), 409, "NOT_APPROVED", state);
            if ("PREPARED".equals(state)) {
                fx.ok(post(project + "/actual-bom/validate"), USER, null);
            }
        }
        String reference = fx.ok(post(project + "/actual-bom/approve"), USER, null).get("approvalReference").asText();
        double expected = 0;
        for (JsonNode l : detail().get("actualBom")) {
            expected += PRIMARY.equals(l.get("skuId").asText()) ? l.get("quantity").asDouble() : 0;
        }
        String list = pdf(project + "/quotation-list");
        assertThat(list).contains(reference, id, "NO PRICES", "Quantity", "Unit")
                // Table cells are extracted without spaces between them.
                .containsPattern(PRIMARY + "((?!PCS).)*?" + (int) expected + " ?PCS")
                .doesNotContain("₹", "GST", "Amount", "Rate", "Discount");
        assertThat(list.split(PRIMARY, -1)).as("one row for each product").hasSize(2);
    }

    // ------------------------------------------------------------------ confirmation

    @Test
    void protectionNeedsAcceptanceAndPayment() throws Exception {
        String reference = approve();
        refused(protect(null), 422, "CONFIRMATION_REQUIRED", "customer accepted");
        for (String missing : List.of("quotationAccepted", "paymentVerified", "approvalReference")) {
            Map<String, Object> body = new HashMap<>(confirmation(reference));
            body.remove(missing);
            refused(protect(body), 422, "CONFIRMATION_REQUIRED", "not protected");
        }
        assertThat(detail().get("actualBomState").asText()).isEqualTo("APPROVED");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM project.protected_product WHERE configuration_design_id = ?",
                Integer.class, id)).as("a refused protection fixes nothing").isZero();

        JsonNode done = fx.ok(post(project + "/actual-bom/protect"), USER, confirmation(reference));
        assertThat(done.get("acceptanceAndPaymentConfirmed").asBoolean()).isTrue();
        assertThat(done.get("protectedBy").asText()).isEqualTo(USER);
        assertThat(done.get("approvalReference").asText()).as("kept, so the list can still be printed").isEqualTo(reference);
        assertThat(pdf(project + "/quotation-list")).contains(reference);
    }

    // ------------------------------------------------------------------ TPS

    @Test
    void theTpsShowsTheWallAndZonesAndIgnoresALaterProductEdit() throws Exception {
        refused(fx.call(post(project + "/tps"), USER, null), 409, "TPS_NOT_ELIGIBLE", "PREPARED");
        JsonNode before = fx.protect(project, USER);
        String first = tps();
        JsonNode wall = before.get("layouts").get(0);
        assertThat(first).contains(before.get("approvalReference").asText(), "As fixed when the BOM was protected",
                "Customer's wall (mm)", wall.get("wallWidthMm").asInt() + " × " + wall.get("wallHeightMm").asInt(),
                "Size in this project (mm)", "from the wall's left edge");

        String name = jdbc.queryForObject("SELECT name FROM product.sku WHERE sku_id = ?", String.class, PRIMARY);
        String material = jdbc.queryForObject("SELECT material FROM product.sku WHERE sku_id = ?", String.class, PRIMARY);
        try {
            jdbc.update("UPDATE product.sku SET name = 'Renamed later', material = 'Changed later' WHERE sku_id = ?", PRIMARY);
            String later = tps();
            assertThat(later).doesNotContain("Renamed later", "Changed later");
            assertThat(content(later)).as("same content, apart from the document number and time").isEqualTo(content(first));
            assertThat(pdf(project + "/quotation-list")).doesNotContain("Renamed later");

            // Protected before this step: nothing was fixed, and the document says so.
            jdbc.update("DELETE FROM project.protected_product WHERE configuration_design_id = ?", id);
            assertThat(tps()).contains("As recorded when this document was generated", "Renamed later");
        } finally {
            jdbc.update("UPDATE product.sku SET name = ?, material = ? WHERE sku_id = ?", name, material, PRIMARY);
        }
    }

    // ------------------------------------------------------------------ helpers

    private JsonNode detail() throws Exception {
        return fx.ok(get(project), USER, null);
    }

    private String approve() throws Exception {
        fx.ok(post(project + "/actual-bom/validate"), USER, null);
        return fx.ok(post(project + "/actual-bom/approve"), USER, null).get("approvalReference").asText();
    }

    private MvcResult protect(Object body) throws Exception {
        return fx.call(post(project + "/actual-bom/protect"), USER, body);
    }

    private String tps() throws Exception {
        String document = fx.ok(post(project + "/tps"), USER, null).get("documentId").asText();
        return pdf(project + "/tps/" + document + "/content");
    }

    private static String content(String text) {
        return text.replaceAll("TPS-\\d{8}-\\d+", "TPS").replaceAll("Generated at \\S+ \\S+ UTC", "");
    }

    private String pdf(String url) throws Exception {
        MvcResult r = fx.call(get(url), USER, null);
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(200);
        PdfReader reader = new PdfReader(r.getResponse().getContentAsByteArray());
        StringBuilder text = new StringBuilder();
        for (int i = 1; i <= reader.getNumberOfPages(); i++) {
            text.append(new PdfTextExtractor(reader).getTextFromPage(i)).append(' ');
        }
        reader.close();
        return text.toString().replaceAll("\\s+", " ");
    }

    private void refused(MvcResult r, int status, String code, String text) throws Exception {
        String content = r.getResponse().getContentAsString();
        assertThat(r.getResponse().getStatus()).as(content).isEqualTo(status);
        assertThat(json.readTree(content).get("code").asText()).isEqualTo(code);
        assertThat(content).contains(text);
    }
}
