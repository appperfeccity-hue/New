package com.perfeccity.wallcraft.design.internal.geometry;

import java.util.ArrayList;
import java.util.List;

/**
 * Stage 4 — deterministic ARC approximation by linear segments (GR-40 to GR-42). Endpoints are preserved exactly;
 * the segment count is the smallest that satisfies both the maximum chord deviation (ED-05) and the maximum angular
 * step (ED-06).
 */
final class ArcApproximation {

    private ArcApproximation() {
    }

    /**
     * Points along an arc in mm, from start to end inclusive.
     *
     * @param sweepRad signed sweep (positive = counter-clockwise)
     */
    static List<double[]> points(double cx, double cy, double r, double startRad, double sweepRad,
                                 double[] exactStart, double[] exactEnd) {
        int n = segmentCount(r, Math.abs(sweepRad));
        List<double[]> pts = new ArrayList<>(n + 1);
        pts.add(exactStart);
        for (int i = 1; i < n; i++) {
            double a = startRad + sweepRad * i / n;
            pts.add(new double[]{cx + r * Math.cos(a), cy + r * Math.sin(a)});
        }
        pts.add(exactEnd);
        return pts;
    }

    static int segmentCount(double r, double sweepAbs) {
        double maxStep = Math.toRadians(PrecisionModel.ARC_MAX_STEP_DEGREES);
        int byAngle = (int) Math.ceil(sweepAbs / maxStep - 1e-12);
        int byChord = 1;
        if (r > PrecisionModel.ARC_MAX_CHORD_DEVIATION_MM) {
            double stepForDeviation = 2 * Math.acos(1 - PrecisionModel.ARC_MAX_CHORD_DEVIATION_MM / r);
            byChord = (int) Math.ceil(sweepAbs / stepForDeviation - 1e-12);
        }
        return Math.max(1, Math.max(byAngle, byChord));
    }

    /** DXF ARC entity (CCW from start to end angle, degrees). */
    static List<double[]> arc(double cx, double cy, double r, double startDeg, double endDeg) {
        double sweep = endDeg - startDeg;
        while (sweep <= 0) {
            sweep += 360;
        }
        while (sweep > 360) {
            sweep -= 360;
        }
        double s = Math.toRadians(startDeg);
        double e = Math.toRadians(startDeg + sweep);
        double[] start = {cx + r * Math.cos(s), cy + r * Math.sin(s)};
        double[] end = {cx + r * Math.cos(e), cy + r * Math.sin(e)};
        return points(cx, cy, r, s, Math.toRadians(sweep), start, end);
    }

    /** Polyline bulge segment p1→p2, bulge = tan(θ/4), θ signed included angle. */
    static List<double[]> bulge(double[] p1, double[] p2, double bulge) {
        double theta = 4 * Math.atan(bulge);
        double dx = p2[0] - p1[0];
        double dy = p2[1] - p1[1];
        double c = Math.hypot(dx, dy);
        if (c == 0) {
            return List.of(p1, p2);
        }
        double r = c / (2 * Math.abs(Math.sin(theta / 2)));
        double mx = (p1[0] + p2[0]) / 2;
        double my = (p1[1] + p2[1]) / 2;
        double offset = (c / 2) / Math.tan(theta / 2);
        double cx = mx + (-dy / c) * offset;
        double cy = my + (dx / c) * offset;
        double start = Math.atan2(p1[1] - cy, p1[0] - cx);
        return points(cx, cy, r, start, theta, p1, p2);
    }
}
