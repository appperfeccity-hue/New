package com.perfeccity.wallcraft.design.internal.geometry;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Stages 5 and 6 — intersection detection and planarization / noding (GR-45). Converts all input segments into
 * non-crossing atomic segments with a shared vertex at every intersection.
 *
 * <p>Handles proper crossings, endpoint-touching, endpoint-to-endpoint connections, T-junctions, multiple segments
 * meeting at one point, collinear overlaps (ED-07 proposed: split both segments at every endpoint of the other that
 * lies on it, then remove duplicate atomic pieces) and duplicates (removed and reported).
 *
 * <p>Intersection detection is an exact pairwise test with bounding-box rejection: O(n²) in the input size. With
 * at most five Zones per Layout the inputs are small, and S3 §12 gives simplicity and reliability priority over a
 * sweep-line implementation.
 */
final class Noder {

    private Noder() {
    }

    record Result(List<Seg> atomic, int duplicatesRemoved, int collinearOverlaps, int crossings) {
    }

    static Result node(List<Seg> segments) {
        int n = segments.size();
        List<TreeSet<Pt>> splits = new ArrayList<>(n);
        for (Seg s : segments) {
            TreeSet<Pt> set = new TreeSet<>();
            set.add(s.a());
            set.add(s.b());
            splits.add(set);
        }
        int collinear = 0;
        int crossings = 0;
        for (int i = 0; i < n; i++) {
            Seg s = segments.get(i);
            for (int j = i + 1; j < n; j++) {
                Seg t = segments.get(j);
                if (!s.boxesOverlap(t)) {
                    continue;
                }
                long o1 = Pt.orient(s.a(), s.b(), t.a());
                long o2 = Pt.orient(s.a(), s.b(), t.b());
                long o3 = Pt.orient(t.a(), t.b(), s.a());
                long o4 = Pt.orient(t.a(), t.b(), s.b());
                if (o1 == 0 && o2 == 0 && o3 == 0 && o4 == 0) {
                    boolean overlap = false;
                    if (s.contains(t.a())) {
                        splits.get(i).add(t.a());
                        overlap |= !t.a().equals(s.a()) && !t.a().equals(s.b());
                    }
                    if (s.contains(t.b())) {
                        splits.get(i).add(t.b());
                        overlap |= !t.b().equals(s.a()) && !t.b().equals(s.b());
                    }
                    if (t.contains(s.a())) {
                        splits.get(j).add(s.a());
                        overlap |= !s.a().equals(t.a()) && !s.a().equals(t.b());
                    }
                    if (t.contains(s.b())) {
                        splits.get(j).add(s.b());
                        overlap |= !s.b().equals(t.a()) && !s.b().equals(t.b());
                    }
                    if (overlap) {
                        collinear++;
                    }
                } else if (Long.signum(o1) * Long.signum(o2) < 0 && Long.signum(o3) * Long.signum(o4) < 0) {
                    Pt p = properIntersection(s, t);
                    splits.get(i).add(p);
                    splits.get(j).add(p);
                    crossings++;
                } else {
                    if (o1 == 0 && s.contains(t.a())) {
                        splits.get(i).add(t.a());
                    }
                    if (o2 == 0 && s.contains(t.b())) {
                        splits.get(i).add(t.b());
                    }
                    if (o3 == 0 && t.contains(s.a())) {
                        splits.get(j).add(s.a());
                    }
                    if (o4 == 0 && t.contains(s.b())) {
                        splits.get(j).add(s.b());
                    }
                }
            }
        }

        // Split each segment at its points, ordered along the segment, and remove duplicate atomic pieces.
        TreeMap<String, Seg> unique = new TreeMap<>();
        int pieces = 0;
        for (int i = 0; i < n; i++) {
            Seg s = segments.get(i);
            List<Pt> pts = new ArrayList<>(splits.get(i));
            long dx = s.b().x() - s.a().x();
            long dy = s.b().y() - s.a().y();
            pts.sort(Comparator.comparingLong(p -> (p.x() - s.a().x()) * dx + (p.y() - s.a().y()) * dy));
            for (int k = 0; k + 1 < pts.size(); k++) {
                Pt p = pts.get(k);
                Pt q = pts.get(k + 1);
                if (p.equals(q)) {
                    continue;
                }
                pieces++;
                Seg piece = new Seg(p, q, s.source()).canonical();
                unique.putIfAbsent(key(piece), piece);
            }
        }
        return new Result(new ArrayList<>(unique.values()), pieces - unique.size(), collinear, crossings);
    }

    static String key(Seg s) {
        return s.a().x() + "," + s.a().y() + ";" + s.b().x() + "," + s.b().y();
    }

    /** Exact rational intersection of two properly crossing segments, quantized once to the grid (GR-37). */
    static Pt properIntersection(Seg s, Seg t) {
        BigInteger d1x = BigInteger.valueOf(s.b().x() - s.a().x());
        BigInteger d1y = BigInteger.valueOf(s.b().y() - s.a().y());
        BigInteger d2x = BigInteger.valueOf(t.b().x() - t.a().x());
        BigInteger d2y = BigInteger.valueOf(t.b().y() - t.a().y());
        BigInteger den = d1x.multiply(d2y).subtract(d1y.multiply(d2x));
        BigInteger wx = BigInteger.valueOf(t.a().x() - s.a().x());
        BigInteger wy = BigInteger.valueOf(t.a().y() - s.a().y());
        BigInteger num = wx.multiply(d2y).subtract(wy.multiply(d2x));
        BigInteger ax = BigInteger.valueOf(s.a().x());
        BigInteger ay = BigInteger.valueOf(s.a().y());
        long x = roundDiv(ax.multiply(den).add(d1x.multiply(num)), den);
        long y = roundDiv(ay.multiply(den).add(d1y.multiply(num)), den);
        return new Pt(x, y);
    }

    /** Half-up rounding of n / d, deterministic for every sign combination. */
    static long roundDiv(BigInteger n, BigInteger d) {
        if (d.signum() < 0) {
            n = n.negate();
            d = d.negate();
        }
        BigInteger twoN = n.shiftLeft(1).add(d);
        BigInteger twoD = d.shiftLeft(1);
        BigInteger[] qr = twoN.divideAndRemainder(twoD);
        BigInteger q = qr[0];
        if (qr[1].signum() < 0) {
            q = q.subtract(BigInteger.ONE);
        }
        return q.longValueExact();
    }

    /**
     * VR-01 — planarization output conditions: no unresolved crossings, overlaps, duplicates, zero-length
     * segments, or endpoints lying inside another segment.
     */
    static List<String> verifyPlanar(List<Seg> atomic) {
        List<String> problems = new ArrayList<>();
        for (int i = 0; i < atomic.size(); i++) {
            Seg s = atomic.get(i);
            if (s.zeroLength()) {
                problems.add("Zero-length atomic segment at " + s.a());
            }
            for (int j = i + 1; j < atomic.size(); j++) {
                Seg t = atomic.get(j);
                if (!s.boxesOverlap(t)) {
                    continue;
                }
                long o1 = Pt.orient(s.a(), s.b(), t.a());
                long o2 = Pt.orient(s.a(), s.b(), t.b());
                long o3 = Pt.orient(t.a(), t.b(), s.a());
                long o4 = Pt.orient(t.a(), t.b(), s.b());
                if (Long.signum(o1) * Long.signum(o2) < 0 && Long.signum(o3) * Long.signum(o4) < 0) {
                    problems.add("Unresolved crossing between " + s.a() + "-" + s.b() + " and " + t.a() + "-" + t.b());
                    continue;
                }
                if (interiorTouch(s, t.a()) || interiorTouch(s, t.b()) || interiorTouch(t, s.a()) || interiorTouch(t, s.b())) {
                    problems.add("Unresolved overlap or T-junction between " + s.a() + "-" + s.b() + " and "
                            + t.a() + "-" + t.b());
                }
            }
        }
        return problems;
    }

    private static boolean interiorTouch(Seg s, Pt p) {
        return !p.equals(s.a()) && !p.equals(s.b()) && s.contains(p);
    }
}
