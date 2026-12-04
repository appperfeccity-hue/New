package com.perfeccity.wallcraft.design.internal.geometry;

/**
 * The single numerical precision model of the Geometry Processing Engine (GR-36, GR-37).
 *
 * <p><b>Proposed engineering defaults pending ED-02 to ED-06 (Q-21).</b>
 * <ul>
 *   <li>ED-02 Coordinate representation: integer micrometres (1 unit = 0.001 mm) held in {@code long}.</li>
 *   <li>ED-03 Quantization: every coordinate is quantized exactly once, half-up to the 0.001 mm grid, by
 *       {@link #quantize(double)} — at normalization and for computed intersection points. No other snapping
 *       exists anywhere in the pipeline (GR-37).</li>
 *   <li>ED-04 Comparison tolerance: two points are equivalent iff they quantize to the same grid point.
 *       Orientation and intersection predicates are exact integer arithmetic. Area-equality tolerance
 *       (GR-18): {@value #AREA_TOLERANCE_MM2} mm².</li>
 *   <li>ED-05 ARC maximum chord deviation: {@value #ARC_MAX_CHORD_DEVIATION_MM} mm.</li>
 *   <li>ED-06 ARC maximum angular step: {@value #ARC_MAX_STEP_DEGREES}°.</li>
 * </ul>
 */
public final class PrecisionModel {

    public static final long UNITS_PER_MM = 1000L;
    /** Coordinates beyond ±100 m are rejected as invalid; this also keeps exact predicates inside {@code long}. */
    public static final long MAX_ABS_COORDINATE = 100_000L * UNITS_PER_MM;
    public static final double AREA_TOLERANCE_MM2 = 1.0;
    public static final double ARC_MAX_CHORD_DEVIATION_MM = 0.5;
    public static final double ARC_MAX_STEP_DEGREES = 10.0;
    public static final int MAX_SEGMENTS = 5_000;

    private PrecisionModel() {
    }

    public static long quantize(double mm) {
        return (long) Math.floor(mm * UNITS_PER_MM + 0.5);
    }

    public static double toMm(long units) {
        return units / (double) UNITS_PER_MM;
    }

    public static boolean inRange(long units) {
        return Math.abs(units) <= MAX_ABS_COORDINATE;
    }
}
