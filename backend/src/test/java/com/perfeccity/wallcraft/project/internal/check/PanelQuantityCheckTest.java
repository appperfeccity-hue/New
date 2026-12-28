package com.perfeccity.wallcraft.project.internal.check;

import com.perfeccity.wallcraft.product.api.ProductRole;
import com.perfeccity.wallcraft.product.api.ProductSpecification;
import com.perfeccity.wallcraft.product.api.ProductSpecification.BomClassification;
import com.perfeccity.wallcraft.project.internal.check.PanelQuantityCheck.Line;
import com.perfeccity.wallcraft.project.internal.check.PanelQuantityCheck.Zone;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PanelQuantityCheckTest {

    /** Each piece covers 0.5 m². */
    private static final Map<String, ProductSpecification> SPECS = Map.of("OAK", spec("OAK", ProductRole.PANEL, "0.5"),
            "ASH", spec("ASH", ProductRole.PANEL, "0.5"), "BARE", spec("BARE", ProductRole.PANEL, null),
            "TRIM", spec("TRIM", ProductRole.SUPPORTING_PRODUCT, null));

    private static ProductSpecification spec(String sku, ProductRole role, String coverage) {
        return new ProductSpecification(sku, "F", "C", "P", "V", sku, null, "ACTIVE", null, null, null,
                coverage == null ? null : new BigDecimal(coverage), "PCS", null, null, null, null, false,
                Set.of(BomClassification.PRIMARY), Map.of(), role, null, null, null);
    }

    /** A Zone of 2 m², so four pieces cover it exactly. */
    private static Zone zone(String label, String sku) {
        return new Zone("A", label, sku, BigDecimal.valueOf(2_000_000));
    }

    private static Line line(int no, String zone, String sku, int quantity) {
        return new Line(no, "A", zone, sku, BigDecimal.valueOf(quantity), "PCS");
    }

    @Test
    void exactOrLargerQuantitiesPass() {
        assertThat(PanelQuantityCheck.check(List.of(zone("Z1", "OAK")), List.of(line(1, "Z1", "OAK", 4)), SPECS)).isEmpty();
        assertThat(PanelQuantityCheck.check(List.of(zone("Z1", "OAK")), List.of(line(1, "Z1", "OAK", 40)), SPECS)).isEmpty();
    }

    @Test
    void aShortfallIsReportedWithoutSuggestingAQuantity() {
        assertThat(PanelQuantityCheck.check(List.of(zone("Z1", "OAK")), List.of(line(1, "Z1", "OAK", 3)), SPECS))
                .singleElement().asString().contains("does not cover the area; 1.50 of 2.00 m²").doesNotContain("4");
        assertThat(PanelQuantityCheck.check(List.of(zone("Z1", "OAK")), List.of(), SPECS)).hasSize(1);
    }

    @Test
    void aLayoutLineIsSharedButNotCountedTwice() {
        List<Zone> two = List.of(zone("Z1", "OAK"), zone("Z2", "OAK"));
        assertThat(PanelQuantityCheck.check(two, List.of(line(1, null, "OAK", 8)), SPECS)).isEmpty();
        assertThat(PanelQuantityCheck.check(two, List.of(line(1, null, "OAK", 7)), SPECS)).hasSize(1);
        assertThat(PanelQuantityCheck.check(two, List.of(line(1, "Z1", "OAK", 2), line(2, null, "OAK", 6)), SPECS)).isEmpty();
        assertThat(PanelQuantityCheck.check(two, List.of(line(1, "Z1", "OAK", 8)), SPECS))
                .as("a line for one Zone does not cover another").singleElement().asString().contains("A/Z2");
    }

    @Test
    void aPanelThatIsNotOnTheWallIsReported() {
        assertThat(PanelQuantityCheck.check(List.of(zone("Z1", "ASH")), List.of(line(1, "Z1", "OAK", 9)), SPECS))
                .hasSize(2).anyMatch(m -> m.contains("Line 1: panel OAK is not the panel used in zone A/Z1"));
    }

    @Test
    void missingCoverageOrAnotherUnitIsNeverAPass() {
        assertThat(PanelQuantityCheck.check(List.of(zone("Z1", "BARE")), List.of(line(1, "Z1", "BARE", 99)), SPECS))
                .anyMatch(m -> m.contains("no coverage recorded"));
        assertThat(PanelQuantityCheck.check(List.of(zone("Z1", "OAK")),
                List.of(new Line(1, "A", "Z1", "OAK", BigDecimal.TEN, "BOX")), SPECS)).anyMatch(m -> m.contains("unit must be PCS"));
    }

    @Test
    void trimsAreNotCompared() {
        assertThat(PanelQuantityCheck.check(List.of(zone("Z1", "OAK")),
                List.of(line(1, "Z1", "OAK", 4), line(2, "Z1", "TRIM", 1)), SPECS)).isEmpty();
    }
}
