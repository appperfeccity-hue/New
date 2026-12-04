package com.perfeccity.wallcraft.design.internal.geometry;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ArcApproximationTest {

    @Test
    void endpointsArePreservedAndChordDeviationIsBounded() {
        double r = 1500;
        List<double[]> pts = ArcApproximation.arc(0, 0, r, 30, 120);
        assertThat(pts.get(0)[0]).isCloseTo(r * Math.cos(Math.toRadians(30)), within(1e-9));
        assertThat(pts.get(pts.size() - 1)[1]).isCloseTo(r * Math.sin(Math.toRadians(120)), within(1e-9));
        double step = Math.toRadians(90.0 / (pts.size() - 1));
        assertThat(Math.toDegrees(step)).isLessThanOrEqualTo(PrecisionModel.ARC_MAX_STEP_DEGREES + 1e-9);
        double sagitta = r * (1 - Math.cos(step / 2));
        assertThat(sagitta).isLessThanOrEqualTo(PrecisionModel.ARC_MAX_CHORD_DEVIATION_MM + 1e-9);
    }

    @Test
    void subdivisionIsDeterministic() {
        assertThat(ArcApproximation.segmentCount(1000, Math.PI)).isEqualTo(ArcApproximation.segmentCount(1000, Math.PI));
        assertThat(ArcApproximation.segmentCount(10, Math.PI / 2)).isEqualTo(9);
    }
}
