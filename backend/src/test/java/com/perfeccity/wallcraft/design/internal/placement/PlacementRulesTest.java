package com.perfeccity.wallcraft.design.internal.placement;

import com.perfeccity.wallcraft.design.internal.placement.PlacementRules.PlacementFact;
import com.perfeccity.wallcraft.design.internal.placement.PlacementRules.ZoneKey;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Owner decision OD-Q33: validation levels A (placement) and B (publication) for Design placements. */
class PlacementRulesTest {

    private static PlacementFact primary(String layout, String zone, String sku) {
        return new PlacementFact(layout, zone, sku, "PRIMARY");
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
                new PlacementFact("A", "Z1", "O1", "OPTION"), new PlacementFact("A", "Z1", "X1", "ADD_ON")))).isEmpty();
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
        assertThat(PlacementRules.completeness(zones, List.of(new PlacementFact("A", "Z1", "O1", "OPTION"))))
                .hasSize(1);
    }

    @Test
    void levelB_everyZoneWithOnePrimaryIsComplete() {
        List<ZoneKey> zones = List.of(new ZoneKey("A", "Z1"), new ZoneKey("A", "Z2"));
        assertThat(PlacementRules.completeness(zones, List.of(primary("A", "Z1", "P1"), primary("A", "Z2", "P1"))))
                .isEmpty();
    }
}
