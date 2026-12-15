package com.perfeccity.wallcraft.bomcalculation.internal.validation;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest.Classification;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest.Line;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult.Violation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BomValidatorTest {

    private final BomValidator validator = new BomValidator();

    private static Line line(String ref, String sku, Classification c, String layout, String zone, String anchor) {
        return new Line(ref, sku, c, c == null, EnumSet.allOf(Classification.class), BigDecimal.ONE, "PCS",
                layout, zone, anchor);
    }

    private List<String> rules(Line... lines) {
        return validator.validate(new BomCalculationRequest("test", List.of(lines))).stream()
                .map(Violation::rule).toList();
    }

    @Test
    void acceptsAllValidCombinations() {
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", "Z1", null))).isEmpty();
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", "Z1", null),
                line("2", "O1", Classification.OPTION, "A", "Z1", "1"))).isEmpty();
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", "Z1", null),
                line("2", "A1", Classification.ADD_ON, "A", "Z1", null))).isEmpty();
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", "Z1", null),
                line("2", "O1", Classification.OPTION, "A", "Z1", "1"),
                line("3", "A1", Classification.ADD_ON, "A", "Z1", "1"),
                line("4", "ADH", null, null, null, null))).isEmpty();
    }

    @Test
    void rejectsOptionOrAddOnWithoutPrimary() {
        assertThat(rules(line("1", "O1", Classification.OPTION, "A", "Z1", null))).contains("INVALID_COMBINATION");
        assertThat(rules(line("1", "A1", Classification.ADD_ON, "A", "Z1", null))).contains("INVALID_COMBINATION");
        // Primary in another zone does not satisfy the zone-level rule.
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", "Z1", null),
                line("2", "A1", Classification.ADD_ON, "A", "Z2", null))).contains("INVALID_COMBINATION");
    }

    @Test
    void zonesWithSameLabelInDifferentLayoutsAreDistinct() {
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", "Z1", null),
                line("2", "A1", Classification.ADD_ON, "B", "Z1", null))).contains("INVALID_COMBINATION");
    }

    @Test
    void optionRequiresAnchorToOwningPrimaryInSameLayout() {
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", null, null),
                line("2", "O1", Classification.OPTION, "A", null, null))).contains("ANCHOR_REQUIRED");
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", null, null),
                line("2", "O1", Classification.OPTION, "A", null, "9"))).contains("ANCHOR_UNKNOWN");
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", null, null),
                line("2", "P2", Classification.PRIMARY, "B", null, null),
                line("3", "O1", Classification.OPTION, "A", null, "2"))).contains("ANCHOR_SCOPE");
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", null, null),
                line("2", "A1", Classification.ADD_ON, "A", null, null),
                line("3", "O1", Classification.OPTION, "A", null, "2"))).contains("ANCHOR_NOT_PRIMARY");
    }

    @Test
    void onlyInstallationProductsMayOmitClassification() {
        Line unclassified = new Line("1", "X", null, false, EnumSet.allOf(Classification.class), BigDecimal.ONE,
                "PCS", null, null, null);
        assertThat(rules(unclassified)).contains("CLASSIFICATION_REQUIRED");
    }

    @Test
    void rejectsClassificationNotPermittedBySku() {
        Line l = new Line("1", "X", Classification.OPTION, false, EnumSet.of(Classification.PRIMARY), BigDecimal.ONE,
                "PCS", "A", null, null);
        assertThat(rules(l)).contains("CLASSIFICATION_NOT_PERMITTED");
    }

    @Test
    void quantityMustBeExplicitAndPositive() {
        Line l = new Line("1", "P1", Classification.PRIMARY, false, EnumSet.allOf(Classification.class),
                BigDecimal.ZERO, "PCS", "A", null, null);
        assertThat(rules(l)).contains("QUANTITY_EXPLICIT_POSITIVE");
    }

    @Test
    void atMostOnePrimarySkuPerZone() {
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", "Z1", null),
                line("2", "P2", Classification.PRIMARY, "A", "Z1", null))).contains("ZONE_PRIMARY_LIMIT");
        // OD-Q33 BOM extension: the same SKU on two PRIMARY lines in one Zone is also rejected.
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", "Z1", null),
                line("2", "P1", Classification.PRIMARY, "A", "Z1", null))).contains("ZONE_PRIMARY_LIMIT");
    }

    @Test
    void atMostThreePrimarySkusPerLayout() {
        List<Line> lines = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            lines.add(line(String.valueOf(i), "P" + i, Classification.PRIMARY, "A", "Z" + i, null));
        }
        assertThat(rules(lines.toArray(Line[]::new))).contains("LAYOUT_PRIMARY_LIMIT");
        assertThat(rules(lines.subList(0, 3).toArray(Line[]::new))).doesNotContain("LAYOUT_PRIMARY_LIMIT");
    }

    @Test
    void reusedPrimarySkuAcrossZonesCountsOnceTowardsTheLayoutMaximum() {
        // OD-Q33: maximum three DISTINCT Primary skuIds per Layout; reuse across Zones is permitted.
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", "Z1", null),
                line("2", "P2", Classification.PRIMARY, "A", "Z2", null),
                line("3", "P3", Classification.PRIMARY, "A", "Z3", null),
                line("4", "P1", Classification.PRIMARY, "A", "Z4", null),
                line("5", "P2", Classification.PRIMARY, "A", "Z5", null))).doesNotContain("LAYOUT_PRIMARY_LIMIT");
    }

    @Test
    void bomValidationIsNotTheAuthorityForZoneCompleteness() {
        // OD-Q33: Zone completeness is enforced by Design publication, not by BOM validation. A BOM that mentions
        // only some Zones is not rejected for that reason.
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", "Z1", null))).isEmpty();
    }

    @Test
    void anchoredPrimaryChildItemsDoNotCountAsOwningPrimaries() {
        assertThat(rules(line("1", "P1", Classification.PRIMARY, "A", "Z1", null),
                line("2", "CONN", Classification.PRIMARY, "A", "Z1", "1"))).doesNotContain("ZONE_PRIMARY_LIMIT");
    }

    // ---- OD-Q33 BOM extension (2026-12-04): one Zone → one Primary placement → one PRIMARY BOM line.

    private static Line qty(Line l, int quantity) {
        return new Line(l.lineRef(), l.skuId(), l.classification(), l.installationProduct(),
                l.permittedClassifications(), BigDecimal.valueOf(quantity), l.unit(), l.layoutRef(), l.zoneRef(),
                l.primaryAnchorRef());
    }

    @org.junit.jupiter.api.Nested
    class OdQ33BomLineCardinality {

        @Test
        void case1_onePrimaryLinePerZoneIsAccepted() {
            assertThat(rules(line("1", "PANEL-A", Classification.PRIMARY, "A", "Z1", null))).isEmpty();
        }

        @Test
        void case2_duplicatePrimaryLinesWithTheSameSkuInOneZoneAreRejected() {
            assertThat(rules(line("1", "PANEL-A", Classification.PRIMARY, "A", "Z1", null),
                    line("2", "PANEL-A", Classification.PRIMARY, "A", "Z1", null))).containsExactly("ZONE_PRIMARY_LIMIT");
        }

        @Test
        void case3_differentPrimarySkusInOneZoneAreRejected() {
            assertThat(rules(line("1", "PANEL-A", Classification.PRIMARY, "A", "Z1", null),
                    line("2", "PANEL-B", Classification.PRIMARY, "A", "Z1", null))).containsExactly("ZONE_PRIMARY_LIMIT");
        }

        @Test
        void case4_samePrimarySkuAcrossDifferentZonesIsAccepted() {
            assertThat(rules(line("1", "PANEL-A", Classification.PRIMARY, "A", "Z1", null),
                    line("2", "PANEL-A", Classification.PRIMARY, "A", "Z2", null))).isEmpty();
        }

        @Test
        void case5_singlePrimaryLineWithQuantityGreaterThanOneIsAccepted() {
            assertThat(rules(qty(line("1", "PANEL-A", Classification.PRIMARY, "A", "Z1", null), 4))).isEmpty();
        }

        @Test
        void case6_optionLinesAnchoredToThePrimaryAreAccepted() {
            // The owner's example for Zone Z1.
            assertThat(rules(qty(line("1", "PANEL-A", Classification.PRIMARY, "A", "Z1", null), 4),
                    qty(line("2", "LIGHT-A", Classification.OPTION, "A", "Z1", "1"), 2),
                    line("3", "ST-PVC-BASE-10", Classification.OPTION, "A", "Z1", "1"),
                    line("4", "FURNITURE-A", Classification.ADD_ON, "A", "Z1", null))).isEmpty();
        }

        @Test
        void case7_addOnLinesRemainIndependent() {
            // No PrimaryAnchorID is required on an independent ADD-ON line (BR-96b), and it is not a Primary line.
            assertThat(rules(line("1", "PANEL-A", Classification.PRIMARY, "A", "Z1", null),
                    line("2", "FURNITURE-A", Classification.ADD_ON, "A", "Z1", null),
                    line("3", "FURNITURE-B", Classification.ADD_ON, "A", "Z1", null))).isEmpty();
        }

        @Test
        void case8_moreThanThreeDistinctPrimarySkusPerLayoutAreRejected() {
            assertThat(rules(line("1", "PANEL-A", Classification.PRIMARY, "A", "Z1", null),
                    line("2", "PANEL-B", Classification.PRIMARY, "A", "Z2", null),
                    line("3", "PANEL-C", Classification.PRIMARY, "A", "Z3", null),
                    line("4", "PANEL-D", Classification.PRIMARY, "A", "Z4", null))).containsExactly("LAYOUT_PRIMARY_LIMIT");
        }

        @Test
        void bomValidationDoesNotJudgeZoneCompleteness() {
            // A BOM line set that covers only Z1 of a multi-Zone Layout is not rejected for missing Zones.
            assertThat(rules(line("1", "PANEL-A", Classification.PRIMARY, "A", "Z1", null))).isEmpty();
        }
    }
}
