package com.perfeccity.wallcraft.product.internal.parameters;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfeccity.wallcraft.product.internal.specifications.TechnicalSpecificationPolicy;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** CPD-01 to CPD-05, CPD-07, CPD-08 (AC-21, AC-22) and C-04 (no invented derivation formulas). */
class ParameterRegistryTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    private static InputStream json(String parameters) {
        return new ByteArrayInputStream(("{\"version\":\"t\",\"parameters\":[" + parameters + "]}")
                .getBytes(StandardCharsets.UTF_8));
    }

    private static String param(String code, String type, String owner) {
        return "{\"code\":\"" + code + "\",\"parameterType\":\"" + type + "\",\"dataType\":\"string\",\"required\":false,"
                + "\"nullable\":true,\"persistenceOwner\":\"" + owner + "\",\"scope\":\"SKU_TECHNICAL_SPECIFICATION\"}";
    }

    @Test
    void invalidDefinitionIsRejectedAtLoad() {
        assertThatThrownBy(() -> ParameterRegistry.load(json("{\"code\":\"X\",\"parameterType\":\"input\"}"), JSON))
                .isInstanceOf(ParameterRegistry.InvalidParameterDefinitionException.class)
                .hasMessageContaining("required").hasMessageContaining("nullable").hasMessageContaining("persistenceOwner");
    }

    @Test
    void unknownParameterTypeIsRejected() {
        assertThatThrownBy(() -> ParameterRegistry.load(json(param("X", "formula", "product")), JSON))
                .isInstanceOf(ParameterRegistry.InvalidParameterDefinitionException.class);
    }

    @Test
    void duplicateCodeIsRejected() {
        assertThatThrownBy(() -> ParameterRegistry.load(json(param("X", "input", "product") + ","
                + param("X", "input", "product")), JSON))
                .isInstanceOf(ParameterRegistry.InvalidParameterDefinitionException.class);
    }

    @Test
    void derivedParameterCannotBeInput() {
        ParameterRegistry r = ParameterRegistry.load(json(param("D", "derived", "product")), JSON);
        assertThat(new TechnicalSpecificationPolicy(r).validateInput(Map.of("D", "1")))
                .singleElement().asString().contains("CPD-05");
    }

    @Test
    void parameterOwnedByAnotherModuleCannotBePersistedByProduct() {
        ParameterRegistry r = ParameterRegistry.load(json(param("Z", "input", "design")), JSON);
        assertThat(new TechnicalSpecificationPolicy(r).validateInput(Map.of("Z", "1")))
                .singleElement().asString().contains("CPD-04");
    }

    @Test
    void placeholderDictionaryLoadsAndDefinesNoInventedDerivedPanelArea() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/cpd/cpd-v1.0.json")) {
            ParameterRegistry r = ParameterRegistry.load(in, JSON);
            assertThat(r.version()).contains("placeholder");
            assertThat(r.find("PANEL_AREA_SQM")).isEmpty();
            assertThat(r.ownedBy("product", TechnicalSpecificationPolicy.SCOPE)).noneMatch(d -> d.derived());
        }
    }
}
