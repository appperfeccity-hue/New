package com.perfeccity.wallcraft.design.internal.geometry;

/** Undirected quantized segment with the id of the input it came from. */
record Seg(Pt a, Pt b, String source) {

    /** Canonical orientation (a &lt; b) for duplicate detection. */
    Seg canonical() {
        return a.compareTo(b) <= 0 ? this : new Seg(b, a, source);
    }

    boolean zeroLength() {
        return a.equals(b);
    }

    /** True when p lies on the closed segment (exact). */
    boolean contains(Pt p) {
        return Pt.orient(a, b, p) == 0
                && Math.min(a.x(), b.x()) <= p.x() && p.x() <= Math.max(a.x(), b.x())
                && Math.min(a.y(), b.y()) <= p.y() && p.y() <= Math.max(a.y(), b.y());
    }

    boolean boxesOverlap(Seg o) {
        return Math.max(a.x(), b.x()) >= Math.min(o.a.x(), o.b.x())
                && Math.max(o.a.x(), o.b.x()) >= Math.min(a.x(), b.x())
                && Math.max(a.y(), b.y()) >= Math.min(o.a.y(), o.b.y())
                && Math.max(o.a.y(), o.b.y()) >= Math.min(a.y(), b.y());
    }
}
