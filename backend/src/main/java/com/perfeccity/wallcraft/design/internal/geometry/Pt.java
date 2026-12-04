package com.perfeccity.wallcraft.design.internal.geometry;

/** Quantized point on the precision grid (integer micrometres). */
record Pt(long x, long y) implements Comparable<Pt> {

    @Override
    public int compareTo(Pt o) {
        int c = Long.compare(x, o.x);
        return c != 0 ? c : Long.compare(y, o.y);
    }

    /** Exact orientation predicate: &gt;0 CCW (c left of a→b), &lt;0 CW, 0 collinear. */
    static long orient(Pt a, Pt b, Pt c) {
        return (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x);
    }

    @Override
    public String toString() {
        return "(" + PrecisionModel.toMm(x) + ", " + PrecisionModel.toMm(y) + ")";
    }
}
