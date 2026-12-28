package com.perfeccity.wallcraft.design.internal.zone;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Only a rectangular Zone can be resized in a project (C2). */
class ZoneShapeTest {

    private static Zone zone(double... xy) {
        List<List<Double>> polygon = new java.util.ArrayList<>();
        for (int i = 0; i < xy.length; i += 2) {
            polygon.add(List.of(xy[i], xy[i + 1]));
        }
        return new Zone(1L, 1, "Z1", BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, polygon, List.of());
    }

    @Test
    void aRectangleIsRecognisedAlsoWithExtraPointsOnASide() {
        Zone z = zone(100, 0, 700, 0, 700, 2800, 100, 2800);
        assertThat(z.rectangular()).isTrue();
        assertThat(z.drawnWidthMm()).isEqualTo(600);
        assertThat(z.drawnHeightMm()).isEqualTo(2800);
        assertThat(zone(0, 0, 600, 0, 600, 1000, 600, 2800, 0, 2800).rectangular()).isTrue();
    }

    @Test
    void otherShapesAreNotRectangles() {
        assertThat(zone(0, 0, 600, 0, 600, 1000, 300, 1000, 300, 2800, 0, 2800).rectangular()).isFalse();
        assertThat(zone(0, 0, 600, 0, 500, 2800, 0, 2800).rectangular()).isFalse();
        assertThat(zone(300, 0, 600, 300, 300, 600, 0, 300).rectangular()).isFalse();
    }
}
