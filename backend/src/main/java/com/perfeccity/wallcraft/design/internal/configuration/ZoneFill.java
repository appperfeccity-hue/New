package com.perfeccity.wallcraft.design.internal.configuration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Whether rectangular Zones, given new sizes, still fill a rectangular Layout with no gap or overlap while each keeps its
 * neighbours. Every Zone edge lies on a line of the published drawing; the new sizes must place those lines without
 * contradiction, and the resulting rectangles must cover the Layout exactly. Answers yes or no; corrects nothing.
 */
final class ZoneFill {

    /** Sizes are stored to a thousandth of a millimetre, so a few roundings stay far below this. */
    static final double TOLERANCE_MM = 0.01;

    private ZoneFill() {
    }

    /** Drawn edges of one Zone and its new size. */
    record Zone(double left, double bottom, double right, double top, double width, double height) {
    }

    static boolean fills(double layoutWidth, double layoutHeight, List<Zone> zones) {
        List<double[]> across = zones.stream().map(z -> new double[]{z.left(), z.right(), z.width()}).toList();
        List<double[]> up = zones.stream().map(z -> new double[]{z.bottom(), z.top(), z.height()}).toList();
        double[] lefts = positions(across, layoutWidth);
        double[] bottoms = positions(up, layoutHeight);
        if (lefts == null || bottoms == null) {
            return false;
        }
        double area = 0;
        for (int i = 0; i < zones.size(); i++) {
            Zone a = zones.get(i);
            if (lefts[i] < -TOLERANCE_MM || bottoms[i] < -TOLERANCE_MM
                    || lefts[i] + a.width() > layoutWidth + TOLERANCE_MM
                    || bottoms[i] + a.height() > layoutHeight + TOLERANCE_MM) {
                return false;
            }
            area += a.width() * a.height();
            for (int j = i + 1; j < zones.size(); j++) {
                Zone b = zones.get(j);
                double x = Math.min(lefts[i] + a.width(), lefts[j] + b.width()) - Math.max(lefts[i], lefts[j]);
                double y = Math.min(bottoms[i] + a.height(), bottoms[j] + b.height()) - Math.max(bottoms[i], bottoms[j]);
                if (x > TOLERANCE_MM && y > TOLERANCE_MM) {
                    return false;
                }
            }
        }
        // Inside the Layout and without overlap, the Zones leave no gap exactly when their areas add up to it.
        return Math.abs(area - layoutWidth * layoutHeight) <= TOLERANCE_MM * 2 * (layoutWidth + layoutHeight);
    }

    /** New start of each span, or null when the sizes contradict each other or do not reach the far edge. */
    private static double[] positions(List<double[]> spans, double total) {
        List<Double> lines = new ArrayList<>();
        spans.stream().flatMap(s -> java.util.stream.Stream.of(s[0], s[1])).sorted().forEach(v -> {
            if (lines.isEmpty() || v - lines.get(lines.size() - 1) > TOLERANCE_MM) {
                lines.add(v);
            }
        });
        double[] at = new double[lines.size()];
        Arrays.fill(at, Double.NaN);
        at[0] = 0;
        boolean changed = true;
        while (changed) {
            changed = false;
            for (double[] s : spans) {
                int from = line(lines, s[0]);
                int to = line(lines, s[1]);
                if (!Double.isNaN(at[from]) && Double.isNaN(at[to])) {
                    at[to] = at[from] + s[2];
                    changed = true;
                } else if (Double.isNaN(at[from]) && !Double.isNaN(at[to])) {
                    at[from] = at[to] - s[2];
                    changed = true;
                } else if (!Double.isNaN(at[from]) && Math.abs(at[to] - at[from] - s[2]) > TOLERANCE_MM) {
                    return null;
                }
            }
        }
        if (Arrays.stream(at).anyMatch(Double::isNaN) || Math.abs(at[at.length - 1] - total) > TOLERANCE_MM) {
            return null;
        }
        return spans.stream().mapToDouble(s -> at[line(lines, s[0])]).toArray();
    }

    private static int line(List<Double> lines, double v) {
        for (int i = 0; i < lines.size(); i++) {
            if (Math.abs(lines.get(i) - v) <= TOLERANCE_MM) {
                return i;
            }
        }
        throw new IllegalStateException("Edge " + v + " is not on a known line");
    }
}
