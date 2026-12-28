package com.perfeccity.wallcraft.bomcalculation.internal.validation;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest.Classification;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest.Line;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest.ProductRole;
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
        return line(ref, sku, c, c == Classification.PRIMARY ? ProductRole.PANEL : null, layout, zone, anchor);
    }

    private static Line line(String ref, String sku, Classification c, ProductRole role, String layout, String zone,
                             String anchor) {
        return new Line(ref, sku, c, c == null, EnumSet.allOf(Classification.class), role, BigDecimal.ONE, "PCS",
                layout, zone, anchor);
    }

    private static Line panel(String ref, String sku, String zone) {
        return line(ref, sku, Classification.PRIMARY, "A", zone, null);
    }

    private static Line support(String ref, String sku, String layout, String zone, String anchor) {
        return line(ref, sku, Classification.PRIMARY, ProductRole.SUPPORTING_PRODUCT, layout, zone, anchor);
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
        Line unclassified = new Line("1", "X", null, false, EnumSet.allOf(Classification.class), null,
                BigDecimal.ONE, "PCS", null, null, null);
        assertThat(rules(unclassified)).contains("CLASSIFICATION_REQUIRED");
    }

    @Test
    void rejectsClassificationNotPermittedBySku() {
        Line l = new Line("1", "X", Classification.OPTION, false, EnumSet.of(Classification.PRIMARY), null, BigDecimal.ONE,
                "PCS", "A", null, null);
        assertThat(rules(l)).contains("CLASSIFICATION_NOT_PERMITTED");
    }

    @Test
    void quantityMustBeExplicitAndPositive() {
        Line l = new Line("1", "P1", Classification.PRIMARY, false, EnumSet.allOf(Classification.class),
                ProductRole.PANEL, BigDecimal.ZERO, "PCS", "A", null, null);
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

    // ---- OD-Q33 BOM extension (2026-12-04): one Zone → one Primary placement → one PRIMARY BOM line.

    private static Line qty(Line l, int quantity) {
        return new Line(l.lineRef(), l.skuId(), l.classification(), l.installationProduct(),
                l.permittedClassifications(), l.productRole(), BigDecimal.valueOf(quantity), l.unit(), l.layoutRef(), l.zoneRef(),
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

    /** OD-C12: the 15 regression tests required before F-12 can close, plus the owner decisions of 2026-12-28. */
    @org.junit.jupiter.api.Nested
    class OdC12ProductRole {

        private final Line panel = panel("1", "PANEL-A", "Z1");

        @Test
        void t01_onePanelPerZonePasses() {
            assertThat(rules(panel)).isEmpty();
        }

        @Test
        void t02_t03_twoPanelLinesInOneZoneFail() {
            assertThat(rules(panel, panel("2", "PANEL-A", "Z1"))).containsExactly("ZONE_PRIMARY_LIMIT");
            assertThat(rules(panel, panel("2", "PANEL-B", "Z1"))).containsExactly("ZONE_PRIMARY_LIMIT");
        }

        @Test
        void t04_t05_connectorAndTrimAnchoredToThePanelPass() {
            assertThat(rules(panel, support("2", "CONN", "A", "Z1", "1"), support("3", "TRIM", "A", "Z1", "1")))
                    .isEmpty();
        }

        @Test
        void t06_panelCarryingAnAnchorFailsAndStillCounts() {
            // F-12: an anchor must not let a second panel escape the Zone limit.
            assertThat(rules(panel, line("2", "PANEL-B", Classification.PRIMARY, "A", "Z1", "1")))
                    .containsExactlyInAnyOrder("PANEL_ANCHORED", "ZONE_PRIMARY_LIMIT");
        }

        @Test
        void t07_supportingProductWithoutAnchorFails() {
            assertThat(rules(panel, support("2", "TRIM", "A", "Z1", null))).containsExactly("ANCHOR_REQUIRED");
        }

        @Test
        void t08_supportingProductAnchoredOutsideItsZoneFails() {
            assertThat(rules(panel, panel("2", "PANEL-A", "Z2"), support("3", "TRIM", "A", "Z2", "1")))
                    .containsExactly("ANCHOR_SCOPE");
            assertThat(rules(panel, support("2", "TRIM", "A", null, "1"))).containsExactly("ANCHOR_SCOPE");
            assertThat(rules(panel, line("2", "PANEL-A", Classification.PRIMARY, "B", "Z1", null),
                    support("3", "TRIM", "B", "Z1", "1"))).containsExactly("ANCHOR_SCOPE");
        }

        @Test
        void t09_t10_anchorToOptionAddOnOrSupportingProductFails() {
            Line option = line("2", "O1", Classification.OPTION, "A", "Z1", "1");
            Line addOn = line("3", "A1", Classification.ADD_ON, "A", "Z1", null);
            assertThat(rules(panel, option, support("4", "TRIM", "A", "Z1", "2"))).containsExactly("ANCHOR_NOT_PRIMARY");
            assertThat(rules(panel, addOn, support("4", "TRIM", "A", "Z1", "3"))).containsExactly("ANCHOR_NOT_PRIMARY");
            // Q-ROLE-1 (owner, 2026-12-28): an OPTION line anchors to a wall panel only, never to a trim.
            assertThat(rules(panel, support("2", "TRIM", "A", "Z1", "1"),
                    line("3", "O1", Classification.OPTION, "A", "Z1", "2"))).containsExactly("ANCHOR_NOT_PRIMARY");
        }

        @Test
        void t11_theProductTruthRoleDecidesWhateverTheSkuIsCalled() {
            assertThat(rules(panel, panel("2", "ACC-TRIM-T10-BLK", "Z1"))).containsExactly("ZONE_PRIMARY_LIMIT");
        }

        @Test
        void t12_samePanelAcrossZonesPasses() {
            assertThat(rules(panel, panel("2", "PANEL-A", "Z2"))).isEmpty();
        }

        @Test
        void t13_t14_onlyPanelsCountTowardsTheLayoutLimit() {
            Line b = panel("2", "PANEL-B", "Z2");
            Line c = panel("3", "PANEL-C", "Z3");
            assertThat(rules(panel, b, c, support("4", "TRIM-1", "A", "Z1", "1"), support("5", "TRIM-2", "A", "Z2", "2"),
                    support("6", "CONN", "A", "Z3", "3"))).isEmpty();
            assertThat(rules(panel, b, c, panel("4", "PANEL-D", "Z4"))).containsExactly("LAYOUT_PRIMARY_LIMIT");
        }

        @Test
        void aPrimaryLineWithoutARoleFailsAndIsNotGivenOne() {
            assertThat(rules(line("1", "NEW", Classification.PRIMARY, null, "A", "Z1", null)))
                    .containsExactly("PRODUCT_ROLE_REQUIRED");
        }
    }
}
