package com.perfeccity.wallcraft.design.internal.configuration;

import com.perfeccity.wallcraft.design.internal.configuration.ZoneFill.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ZoneFillTest {

    private static Zone column(double left, double right, double width) {
        return new Zone(left, 0, right, 2800, width, 2800);
    }

    @Test
    void columnsMayTradeWidthWhileTheyFillTheLayout() {
        assertThat(ZoneFill.fills(3000, 2800, List.of(column(0, 1000, 1000), column(1000, 2000, 1000),
                column(2000, 3000, 1000)))).isTrue();
        assertThat(ZoneFill.fills(3000, 2800, List.of(column(2000, 3000, 1200), column(0, 1000, 900),
                column(1000, 2000, 900)))).as("in any order").isTrue();
        assertThat(ZoneFill.fills(3300, 2800, List.of(column(0, 1000, 1100), column(1000, 2000, 1100),
                column(2000, 3000, 1100)))).as("a wider layout").isTrue();
    }

    @Test
    void aGapOrAnOverlapIsFound() {
        List<Zone> gap = List.of(column(0, 1000, 1000), column(1000, 2000, 900), column(2000, 3000, 1000));
        assertThat(ZoneFill.fills(3000, 2800, gap)).isFalse();
        List<Zone> overlap = List.of(column(0, 1000, 1000), column(1000, 2000, 1100), column(2000, 3000, 1000));
        assertThat(ZoneFill.fills(3000, 2800, overlap)).isFalse();
        assertThat(ZoneFill.fills(3000, 2800, List.of(new Zone(0, 0, 3000, 2800, 3000, 2700)))).isFalse();
    }

    @Test
    void zonesAboveEachOtherMustAgreeOnTheirSharedEdges() {
        // One tall Zone on the left, two on the right above each other.
        assertThat(ZoneFill.fills(3000, 2800, List.of(new Zone(0, 0, 1000, 2800, 1200, 2800),
                new Zone(1000, 0, 3000, 1400, 1800, 1000), new Zone(1000, 1400, 3000, 2800, 1800, 1800)))).isTrue();
        assertThat(ZoneFill.fills(3000, 2800, List.of(new Zone(0, 0, 1000, 2800, 1200, 2800),
                new Zone(1000, 0, 3000, 1400, 1800, 1000), new Zone(1000, 1400, 3000, 2800, 1900, 1800)))).isFalse();
    }

    @Test
    void rowsWithDifferentDividersAreIndependent() {
        assertThat(ZoneFill.fills(3000, 2000, List.of(new Zone(0, 0, 1000, 1000, 2000, 1000),
                new Zone(1000, 0, 3000, 1000, 1000, 1000), new Zone(0, 1000, 1500, 2000, 1500, 1000),
                new Zone(1500, 1000, 3000, 2000, 1500, 1000)))).isTrue();
    }

    @Test
    void roundingToAThousandthOfAMillimetreIsNotAGap() {
        assertThat(ZoneFill.fills(1000, 2800, List.of(column(0, 1000, 333.333), column(1000, 2000, 333.333),
                column(2000, 3000, 333.333)))).isTrue();
    }
}
