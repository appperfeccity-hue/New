package com.perfeccity.wallcraft.project.internal.placement;

import com.perfeccity.wallcraft.project.internal.placement.ActualPlacementRules.Fact;
import com.perfeccity.wallcraft.product.api.ProductRole;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Validation level C (OD-Q33) and placement containment (C-02, BR-30, BR-52) for Consultant configuration. */
class ActualPlacementRulesTest {

    private static final List<List<Double>> SQUARE = List.of(
            List.of(0.0, 0.0), List.of(1000.0, 0.0), List.of(1000.0, 1000.0), List.of(0.0, 1000.0));

    private static Fact primary(String zone, String sku) {
        return new Fact("A", zone, sku, "PRIMARY", ProductRole.PANEL);
    }

    @Test
    void positionInsideZoneIsAccepted() {
        assertThat(ActualPlacementRules.insideZone(SQUARE, BigDecimal.valueOf(500), BigDecimal.valueOf(500))).isTrue();
    }

    @Test
    void positionOnZoneBoundaryIsAccepted() {
        assertThat(ActualPlacementRules.insideZone(SQUARE, BigDecimal.valueOf(1000), BigDecimal.valueOf(300))).isTrue();
    }

    @Test
    void positionOutsideZoneIsRejected() {
        assertThat(ActualPlacementRules.insideZone(SQUARE, BigDecimal.valueOf(1500), BigDecimal.valueOf(500))).isFalse();
        assertThat(ActualPlacementRules.insideZone(SQUARE, BigDecimal.valueOf(-1), BigDecimal.valueOf(500))).isFalse();
    }

    @Test
    void missingZonePolygonRejectsAPosition() {
        assertThat(ActualPlacementRules.insideZone(List.of(), BigDecimal.ONE, BigDecimal.ONE)).isFalse();
    }

    @Test
    void preservedStructureIsAccepted() {
        assertThat(ActualPlacementRules.check(List.of(primary("Z1", "P1"), primary("Z2", "P1")),
                Set.of("A/Z1", "A/Z2"))).isEmpty();
    }

    @Test
    void zoneLosingItsPrimaryIsRejected() {
        assertThat(ActualPlacementRules.check(List.of(primary("Z1", "P1")), Set.of("A/Z1", "A/Z2")))
                .singleElement().asString().contains("A/Z2").contains("OD-Q33");
    }

    @Test
    void variantSwapExceedingThreeDistinctPrimariesIsRejected() {
        assertThat(ActualPlacementRules.check(List.of(primary("Z1", "P1"), primary("Z2", "P2"), primary("Z3", "P3"),
                primary("Z4", "P4")), Set.of("A/Z1", "A/Z2", "A/Z3", "A/Z4")))
                .singleElement().asString().contains("BR-91");
    }

    @Test
    void secondDistinctPrimaryInAZoneIsRejected() {
        assertThat(ActualPlacementRules.check(List.of(primary("Z1", "P1"), primary("Z1", "P2")), Set.of("A/Z1")))
                .singleElement().asString().contains("BR-90");
    }

    @Test
    void case8_consultantModificationIntroducingDuplicatePrimaryPlacementsIsRejected() {
        // OD-Q33: identical skuId in one Zone is still two Primary placements.
        assertThat(ActualPlacementRules.check(List.of(primary("Z1", "PANEL-A"), primary("Z1", "PANEL-A"),
                primary("Z2", "PANEL-A")), Set.of("A/Z1", "A/Z2")))
                .singleElement().asString().contains("Zone A/Z1 would have 2 Primary placements");
    }

    @Test
    void trimsDoNotCountAndDoNotCompleteAZone() {
        // OD-C12 decision 5 (F-13).
        Fact trim = new Fact("A", "Z1", "TRIM", "PRIMARY", ProductRole.SUPPORTING_PRODUCT);
        assertThat(ActualPlacementRules.check(List.of(primary("Z1", "P1"), trim), Set.of("A/Z1"))).isEmpty();
        assertThat(ActualPlacementRules.check(List.of(trim), Set.of("A/Z1"))).singleElement().asString().contains("A/Z1");
    }
}
