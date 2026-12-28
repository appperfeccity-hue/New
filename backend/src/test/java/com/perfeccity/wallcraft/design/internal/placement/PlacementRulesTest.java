package com.perfeccity.wallcraft.design.internal.placement;

import com.perfeccity.wallcraft.design.internal.placement.PlacementRules.PlacementFact;
import com.perfeccity.wallcraft.design.internal.placement.PlacementRules.ZoneKey;
import com.perfeccity.wallcraft.product.api.ProductRole;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Owner decision OD-Q33: validation levels A (placement) and B (publication) for Design placements. */
class PlacementRulesTest {

    private static PlacementFact primary(String layout, String zone, String sku) {
        return new PlacementFact(layout, zone, sku, "PRIMARY", ProductRole.PANEL);
    }

    @Test
    void levelA_secondDistinctPrimaryInAZoneIsRejected() {
        assertThat(PlacementRules.check(List.of(primary("A", "Z1", "P1"), primary("A", "Z1", "P2"))))
                .singleElement().asString().contains("BR-90");
    }

    @Test
    void levelA_fourDistinctPrimarySkusInALayoutAreRejected() {
        assertThat(PlacementRules.check(List.of(primary("A", "Z1", "P1"), primary("A", "Z2", "P2"),
                primary("A", "Z3", "P3"), primary("A", "Z4", "P4"))))
                .singleElement().asString().contains("BR-91");
    }

    @Test
    void levelA_reuseOfAPrimarySkuAcrossZonesIsPermitted() {
        // Five Zones, three distinct skuIds: reuse is permitted and counts once (BR-92, OD-Q33).
        assertThat(PlacementRules.check(List.of(primary("A", "Z1", "P1"), primary("A", "Z2", "P2"),
                primary("A", "Z3", "P3"), primary("A", "Z4", "P1"), primary("A", "Z5", "P2")))).isEmpty();
    }

    @Test
    void levelA_layoutsAreCountedIndependently() {
        assertThat(PlacementRules.check(List.of(primary("A", "Z1", "P1"), primary("A", "Z2", "P2"),
                primary("A", "Z3", "P3"), primary("B", "Z1", "P4")))).isEmpty();
    }

    @Test
    void levelA_nonPrimaryPlacementsDoNotCount() {
        assertThat(PlacementRules.check(List.of(primary("A", "Z1", "P1"),
                new PlacementFact("A", "Z1", "O1", "OPTION", null), new PlacementFact("A", "Z1", "X1", "ADD_ON", null)))).isEmpty();
    }

    @Test
    void levelB_emptyZoneBlocksPublication() {
        List<ZoneKey> zones = List.of(new ZoneKey("A", "Z1"), new ZoneKey("A", "Z2"));
        assertThat(PlacementRules.completeness(zones, List.of(primary("A", "Z1", "P1"))))
                .singleElement().asString().contains("Zone A/Z2").contains("OD-Q33");
    }

    @Test
    void levelB_zoneWithOnlyAnOptionIsIncomplete() {
        List<ZoneKey> zones = List.of(new ZoneKey("A", "Z1"));
        assertThat(PlacementRules.completeness(zones, List.of(new PlacementFact("A", "Z1", "O1", "OPTION", null))))
                .hasSize(1);
    }

    @Test
    void levelB_everyZoneWithOnePrimaryIsComplete() {
        List<ZoneKey> zones = List.of(new ZoneKey("A", "Z1"), new ZoneKey("A", "Z2"));
        assertThat(PlacementRules.completeness(zones, List.of(primary("A", "Z1", "P1"), primary("A", "Z2", "P1"))))
                .isEmpty();
    }

    // ---- OD-Q33 clarification (2026-12-04): Primary placement cardinality per Zone, required regression set.

    @org.junit.jupiter.api.Nested
    class OdQ33PlacementCardinality {

        @Test
        void case1_onePrimaryPlacementInAZoneIsAccepted() {
            assertThat(PlacementRules.check(List.of(primary("A", "Z1", "PANEL-A")))).isEmpty();
        }

        @Test
        void case2_twoPrimaryPlacementsWithTheSameSkuInOneZoneAreRejected() {
            assertThat(PlacementRules.check(List.of(primary("A", "Z1", "PANEL-A"), primary("A", "Z1", "PANEL-A"))))
                    .singleElement().asString().contains("Zone A/Z1 has 2 Primary placements");
        }

        @Test
        void case3_twoPrimaryPlacementsWithDifferentSkusInOneZoneAreRejected() {
            assertThat(PlacementRules.check(List.of(primary("A", "Z1", "PANEL-A"), primary("A", "Z1", "PANEL-B"))))
                    .singleElement().asString().contains("Zone A/Z1 has 2 Primary placements");
        }

        @Test
        void case4_sameSkuReusedAcrossTwoZonesIsAccepted() {
            assertThat(PlacementRules.check(List.of(primary("A", "Z1", "PANEL-A"), primary("A", "Z2", "PANEL-A"))))
                    .isEmpty();
        }

        @Test
        void case5_threeDistinctPrimarySkusAcrossALayoutAreAccepted() {
            assertThat(PlacementRules.check(List.of(primary("A", "Z1", "PANEL-A"), primary("A", "Z2", "PANEL-B"),
                    primary("A", "Z3", "PANEL-C")))).isEmpty();
        }

        @Test
        void case6_fourDistinctPrimarySkusAcrossALayoutAreRejected() {
            assertThat(PlacementRules.check(List.of(primary("A", "Z1", "PANEL-A"), primary("A", "Z2", "PANEL-B"),
                    primary("A", "Z3", "PANEL-C"), primary("A", "Z4", "PANEL-D"))))
                    .singleElement().asString().contains("4 distinct Primary SKUs");
        }

        @Test
        void case7_publicationWithAnEmptyPrimaryZoneIsRejected() {
            List<ZoneKey> zones = List.of(new ZoneKey("A", "Z1"), new ZoneKey("A", "Z2"));
            assertThat(PlacementRules.completeness(zones, List.of(primary("A", "Z1", "PANEL-A"))))
                    .singleElement().asString().contains("Zone A/Z2 has no Primary placement");
        }

        @Test
        void separateValidations_bothViolationsAreReportedIndependently() {
            // A duplicate placement in one Zone and a fourth distinct skuId are two separate violations.
            assertThat(PlacementRules.check(List.of(primary("A", "Z1", "PANEL-A"), primary("A", "Z1", "PANEL-A"),
                    primary("A", "Z2", "PANEL-B"), primary("A", "Z3", "PANEL-C"), primary("A", "Z4", "PANEL-D"))))
                    .hasSize(2);
        }
    }

    // ---- OD-C12 decision 5: only PANEL-role placements count (F-13).

    private static PlacementFact trim(String zone) {
        return new PlacementFact("A", zone, "TRIM-" + zone, "PRIMARY", ProductRole.SUPPORTING_PRODUCT);
    }

    @Test
    void aTrimBesideAPanelIsAcceptedAndDoesNotCount() {
        assertThat(PlacementRules.check(List.of(primary("A", "Z1", "P1"), trim("Z1"), primary("A", "Z2", "P2"), trim("Z2"),
                primary("A", "Z3", "P3"), trim("Z3")))).isEmpty();
    }

    @Test
    void aZoneWithOnlyATrimOrARolelessProductIsIncomplete() {
        List<ZoneKey> zones = List.of(new ZoneKey("A", "Z1"));
        assertThat(PlacementRules.completeness(zones, List.of(trim("Z1")))).hasSize(1);
        assertThat(PlacementRules.completeness(zones, List.of(new PlacementFact("A", "Z1", "NEW", "PRIMARY", null))))
                .hasSize(1);
    }
}
