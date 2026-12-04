package com.perfeccity.wallcraft.design.internal.geometry;

import com.perfeccity.wallcraft.design.internal.geometry.Dcel.Face;
import com.perfeccity.wallcraft.design.internal.geometry.Dcel.FaceType;
import com.perfeccity.wallcraft.design.internal.geometry.Dcel.HalfEdge;
import com.perfeccity.wallcraft.design.internal.geometry.Dcel.Vertex;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Arc;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Line;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.PolyVertex;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Polyline;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Primitive;
import com.perfeccity.wallcraft.design.internal.geometry.ValidatedGeometry.FaceResult;
import com.perfeccity.wallcraft.design.internal.geometry.ValidatedGeometry.Point;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * 2D Geometry Processing Engine (S3). Executes the canonical 18-stage pipeline (§12.6) as one atomic operation:
 * either a fully validated planar subdivision is released, or the candidate is rejected with validation errors and
 * nothing is released (GR-80). Single-process and deterministic (§12.12).
 *
 * <p>The engine is a technical capability of Mini CAD inside the design module. It creates and persists no Zone,
 * Placement, SKU or BOM data (GR-82); Face → Zone association is Mini CAD business logic performed afterwards.
 */
@Component
public class GeometryEngine {

    static final String BOUNDARY = "LAYOUT_BOUNDARY";

    public ValidatedGeometry process(GeometryInput input) {
        List<String> warnings = new ArrayList<>();

        // Stage 1 — collect rectangular Layout boundary (GR-02, GR-32).
        long w = PrecisionModel.quantize(input.layoutWidthMm());
        long h = PrecisionModel.quantize(input.layoutHeightMm());
        if (!Double.isFinite(input.layoutWidthMm()) || !Double.isFinite(input.layoutHeightMm()) || w <= 0 || h <= 0
                || !PrecisionModel.inRange(w) || !PrecisionModel.inRange(h)) {
            throw reject(1, "LAYOUT_INVALID", "Layout width and height must be positive finite millimetre values up to 100 m");
        }
        Pt p00 = new Pt(0, 0);
        Pt pw0 = new Pt(w, 0);
        Pt pwh = new Pt(w, h);
        Pt p0h = new Pt(0, h);
        List<Seg> boundary = List.of(new Seg(p00, pw0, BOUNDARY), new Seg(pw0, pwh, BOUNDARY),
                new Seg(pwh, p0h, BOUNDARY), new Seg(p0h, p00, BOUNDARY));

        // Stage 2 — collect selected DXF geometry.
        List<GeometryError> errors = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (Primitive p : input.primitives()) {
            if (p == null || p.sourceId() == null || !ids.add(p.sourceId())) {
                errors.add(new GeometryError(2, "PRIMITIVE_INVALID", "Every selected entity needs a unique id"));
            }
        }
        failIfAny(errors);

        // Stage 3 — coordinate normalization; Stage 4 — ARC approximation. Output: quantized internal segments.
        List<Seg> internal = new ArrayList<>();
        double f = input.unit().mmPerUnit();
        for (Primitive p : input.primitives()) {
            List<List<double[]>> chains = switch (p) {
                case Line l -> List.of(List.of(mm(l.x1(), l.y1(), input, f), mm(l.x2(), l.y2(), input, f)));
                case Polyline pl -> List.of(polylinePoints(pl, input, f, errors));
                case Arc a -> {
                    if (!(a.radius() > 0) || !Double.isFinite(a.radius())) {
                        errors.add(new GeometryError(4, "ARC_INVALID", "ARC " + a.sourceId() + " has an invalid radius"));
                        yield List.of();
                    }
                    double[] c = mm(a.cx(), a.cy(), input, f);
                    yield List.of(ArcApproximation.arc(c[0], c[1], a.radius() * f, a.startDeg(), a.endDeg()));
                }
            };
            for (List<double[]> chain : chains) {
                Pt prev = null;
                for (double[] q : chain) {
                    if (!Double.isFinite(q[0]) || !Double.isFinite(q[1])) {
                        errors.add(new GeometryError(3, "COORDINATE_INVALID", "Entity " + p.sourceId() + " has a non-finite coordinate"));
                        prev = null;
                        break;
                    }
                    Pt pt = new Pt(PrecisionModel.quantize(q[0]), PrecisionModel.quantize(q[1]));
                    if (!PrecisionModel.inRange(pt.x()) || !PrecisionModel.inRange(pt.y())) {
                        errors.add(new GeometryError(3, "COORDINATE_INVALID", "Entity " + p.sourceId() + " has a coordinate beyond ±100 m"));
                        break;
                    }
                    if (prev != null) {
                        if (prev.equals(pt)) {
                            if (p instanceof Line) {
                                errors.add(new GeometryError(3, "ZERO_LENGTH_SEGMENT", "LINE " + p.sourceId() + " has zero length"));
                            } else {
                                warnings.add("Repeated vertex removed in " + p.sourceId() + " at " + pt);
                            }
                        } else {
                            internal.add(new Seg(prev, pt, p.sourceId()));
                        }
                    }
                    prev = pt;
                }
            }
        }
        failIfAny(errors);
        if (internal.size() + 4 > PrecisionModel.MAX_SEGMENTS) {
            throw reject(4, "TOO_MANY_SEGMENTS", "Selected geometry exceeds " + PrecisionModel.MAX_SEGMENTS + " segments");
        }

        // Layout containment policy (ED-08 proposed): geometry must lie inside or on the Layout boundary.
        // Anything outside is rejected, never silently clipped (GR-48).
        for (Seg s : internal) {
            if (!inside(s.a(), w, h) || !inside(s.b(), w, h)) {
                errors.add(new GeometryError(3, "GEOMETRY_OUTSIDE_LAYOUT",
                        "Entity " + s.source() + " extends outside the Layout (" + s.a() + " → " + s.b() + "); it is not clipped"));
            }
        }
        failIfAny(errors);

        // Stages 5–6 — intersection detection and planarization / noding.
        List<Seg> all = new ArrayList<>(boundary);
        all.addAll(internal);
        Noder.Result noded = Noder.node(all);
        if (noded.duplicatesRemoved() > 0) {
            warnings.add(noded.duplicatesRemoved() + " duplicate atomic segment(s) removed");
        }
        if (noded.collinearOverlaps() > 0) {
            warnings.add(noded.collinearOverlaps() + " collinear overlap(s) resolved");
        }
        List<String> planarProblems = Noder.verifyPlanar(noded.atomic());
        if (!planarProblems.isEmpty()) {
            throw new GeometryRejectedException(planarProblems.stream()
                    .map(m -> new GeometryError(6, "UNRESOLVED_INTERSECTION", m)).toList());
        }

        // Stages 7–13 — DCEL construction (no Half-Edge exists before planarization completed: GR-45).
        Dcel dcel = construct(noded.atomic(), errors);
        failIfAny(errors);

        // Stages 14–17 — validation.
        validateOrientation(dcel, w, h, errors);
        failIfAny(errors);
        DcelValidator.validateStructure(dcel, w, h, errors);
        failIfAny(errors);
        DcelValidator.validateGeometry(dcel, noded.atomic(), w, h, errors);
        failIfAny(errors);
        DcelValidator.validateAreaAndPartition(dcel, w, h, errors);
        failIfAny(errors);

        // Stage 18 — commit / release of the validated geometry.
        return release(dcel, w, h, internal.size() + 4, noded.atomic().size(), warnings);
    }

    // ---------------------------------------------------------------- stages 3–4 helpers

    private static double[] mm(double x, double y, GeometryInput in, double f) {
        return new double[]{(x - in.originX()) * f, (y - in.originY()) * f};
    }

    private static List<double[]> polylinePoints(Polyline pl, GeometryInput in, double f, List<GeometryError> errors) {
        List<PolyVertex> vs = pl.vertices();
        if (vs.size() < 2) {
            errors.add(new GeometryError(2, "POLYLINE_INVALID", "Polyline " + pl.sourceId() + " needs at least two vertices"));
            return List.of();
        }
        List<double[]> out = new ArrayList<>();
        int count = pl.closed() ? vs.size() : vs.size() - 1;
        out.add(mm(vs.get(0).x(), vs.get(0).y(), in, f));
        for (int i = 0; i < count; i++) {
            PolyVertex a = vs.get(i);
            PolyVertex b = vs.get((i + 1) % vs.size());
            double[] pa = mm(a.x(), a.y(), in, f);
            double[] pb = mm(b.x(), b.y(), in, f);
            if (a.bulge() != 0 && Double.isFinite(a.bulge())) {
                List<double[]> arc = ArcApproximation.bulge(pa, pb, a.bulge());
                out.addAll(arc.subList(1, arc.size()));
            } else {
                out.add(pb);
            }
        }
        return out;
    }

    private static boolean inside(Pt p, long w, long h) {
        return p.x() >= 0 && p.x() <= w && p.y() >= 0 && p.y() <= h;
    }

    // ---------------------------------------------------------------- stages 7–13

    private static Dcel construct(List<Seg> atomic, List<GeometryError> errors) {
        Dcel d = new Dcel();

        // Stage 7 — vertex construction: one unique Vertex per distinct grid point (GR-50, GR-51).
        TreeMap<Pt, Vertex> registry = new TreeMap<>();
        for (Seg s : atomic) {
            registry.putIfAbsent(s.a(), null);
            registry.putIfAbsent(s.b(), null);
        }
        for (Pt p : registry.keySet()) {
            Vertex v = new Vertex(d.vertices.size(), p);
            d.vertices.add(v);
            registry.put(p, v);
        }

        // Stages 8–9 — Half-Edge construction and twin assignment (GR-55, GR-56).
        for (Seg s : atomic) {
            Vertex a = registry.get(s.a());
            Vertex b = registry.get(s.b());
            HalfEdge h1 = new HalfEdge(d.halfEdges.size(), a);
            d.halfEdges.add(h1);
            HalfEdge h2 = new HalfEdge(d.halfEdges.size(), b);
            d.halfEdges.add(h2);
            h1.twin = h2;
            h2.twin = h1;
            a.outgoingCcw.add(h1);
            b.outgoingCcw.add(h2);
            if (a.outgoing == null) {
                a.outgoing = h1;
            }
            if (b.outgoing == null) {
                b.outgoing = h2;
            }
        }

        // Dangling edges and disconnected components are rejected in the MVP (GR-70).
        for (Vertex v : d.vertices) {
            if (v.outgoingCcw.size() < 2) {
                errors.add(new GeometryError(7, "DANGLING_EDGE",
                        "Vertex " + v.p + " has degree " + v.outgoingCcw.size() + "; dividing geometry must connect at both ends"));
            }
        }
        if (!connected(d)) {
            errors.add(new GeometryError(7, "DISCONNECTED_COMPONENT",
                    "Selected geometry contains a component not connected to the Layout boundary (Zone holes are excluded)"));
        }
        if (!errors.isEmpty()) {
            return d;
        }

        // Stage 10 — angular sorting, counter-clockwise, exact predicates (GR-60, GR-61).
        for (Vertex v : d.vertices) {
            v.outgoingCcw.sort((e1, e2) -> compareCcw(v, e1, e2, errors));
        }
        if (!errors.isEmpty()) {
            return d;
        }

        // Stage 11 — Next/Prev linking: h.next = predecessor_CCW(h.twin) at Destination(h) (GR-20, GR-65).
        for (HalfEdge e : d.halfEdges) {
            Vertex dest = e.destination();
            List<HalfEdge> ring = dest.outgoingCcw;
            int idx = ring.indexOf(e.twin);
            HalfEdge next = ring.get((idx - 1 + ring.size()) % ring.size());
            e.next = next;
            next.prev = e;
        }

        // Stage 12 — Face extraction.
        for (HalfEdge start : d.halfEdges) {
            if (start.face != null) {
                continue;
            }
            Face face = new Face(d.faces.size());
            face.boundary = start;
            HalfEdge current = start;
            int guard = 0;
            do {
                if (current.face != null) {
                    errors.add(new GeometryError(12, "INVALID_TOPOLOGY", "Half-Edge visited twice during face extraction"));
                    return d;
                }
                current.face = face;
                face.cycle.add(current);
                Pt a = current.origin.p;
                Pt b = current.destination().p;
                face.twiceSignedArea = Math.addExact(face.twiceSignedArea,
                        Math.subtractExact(Math.multiplyExact(a.x(), b.y()), Math.multiplyExact(b.x(), a.y())));
                current = current.next;
                if (++guard > d.halfEdges.size()) {
                    errors.add(new GeometryError(12, "OPEN_CYCLE", "Boundary cycle does not close"));
                    return d;
                }
            } while (current != start);
            d.faces.add(face);
        }

        // Stage 13 — Infinite Face identification: the face left of the Half-Edge leaving the Layout origin
        // upward along the left boundary (exterior side), confirmed by orientation and boundary incidence (GR-77).
        Vertex origin = registry.get(new Pt(0, 0));
        for (HalfEdge e : origin.outgoingCcw) {
            Pt dest = e.destination().p;
            if (dest.x() == 0 && dest.y() > 0) {
                d.infinite = e.face;
            }
        }
        if (d.infinite == null) {
            errors.add(new GeometryError(13, "INFINITE_FACE_NOT_FOUND", "Exterior face could not be identified"));
            return d;
        }
        d.infinite.type = FaceType.INFINITE;
        return d;
    }

    private static int compareCcw(Vertex v, HalfEdge e1, HalfEdge e2, List<GeometryError> errors) {
        if (e1 == e2) {
            return 0;
        }
        long x1 = e1.destination().p.x() - v.p.x();
        long y1 = e1.destination().p.y() - v.p.y();
        long x2 = e2.destination().p.x() - v.p.x();
        long y2 = e2.destination().p.y() - v.p.y();
        int h1 = (y1 > 0 || (y1 == 0 && x1 > 0)) ? 0 : 1;
        int h2 = (y2 > 0 || (y2 == 0 && x2 > 0)) ? 0 : 1;
        if (h1 != h2) {
            return Integer.compare(h1, h2);
        }
        long cross = x1 * y2 - y1 * x2;
        if (cross == 0) {
            errors.add(new GeometryError(10, "AMBIGUOUS_ROTATION", "Overlapping outgoing Half-Edges at " + v.p));
            return Integer.compare(e1.id, e2.id);
        }
        return cross > 0 ? -1 : 1;
    }

    private static boolean connected(Dcel d) {
        if (d.vertices.isEmpty()) {
            return false;
        }
        Set<Integer> seen = new HashSet<>();
        ArrayDeque<Vertex> queue = new ArrayDeque<>();
        queue.add(d.vertices.get(0));
        seen.add(0);
        while (!queue.isEmpty()) {
            Vertex v = queue.poll();
            for (HalfEdge e : v.outgoingCcw) {
                Vertex u = e.destination();
                if (seen.add(u.id)) {
                    queue.add(u);
                }
            }
        }
        return seen.size() == d.vertices.size();
    }

    // ---------------------------------------------------------------- stage 14

    /** Bounded faces counter-clockwise; Infinite Face clockwise along the Layout boundary (GR-76). */
    private static void validateOrientation(Dcel d, long w, long h, List<GeometryError> errors) {
        for (Face f : d.faces) {
            if (f == d.infinite) {
                if (f.twiceSignedArea >= 0) {
                    errors.add(new GeometryError(14, "INFINITE_FACE_ORIENTATION", "Infinite Face must be traversed clockwise"));
                }
                for (HalfEdge e : f.cycle) {
                    if (!DcelValidator.onBoundary(e, w, h)) {
                        errors.add(new GeometryError(14, "INFINITE_FACE_BOUNDARY",
                                "Infinite Face boundary must follow the rectangular Layout boundary"));
                        break;
                    }
                }
            } else if (f.twiceSignedArea <= 0) {
                errors.add(new GeometryError(14, "BOUNDED_FACE_ORIENTATION",
                        "Bounded face " + f.id + " is not counter-clockwise (unsupported disconnected or repeated boundary)"));
            }
        }
    }

    // ---------------------------------------------------------------- stage 18

    private static ValidatedGeometry release(Dcel d, long w, long h, int inputSegments, int atomicSegments,
                                             List<String> warnings) {
        List<Face> bounded = d.faces.stream().filter(f -> f != d.infinite).toList();
        record Tmp(Face face, List<Point> polygon, double area, double cx, double cy) {
        }
        List<Tmp> tmp = new ArrayList<>();
        for (Face f : bounded) {
            List<Pt> pts = f.cycle.stream().map(e -> e.origin.p).toList();
            int start = 0;
            for (int i = 1; i < pts.size(); i++) {
                Pt a = pts.get(i);
                Pt b = pts.get(start);
                if (a.y() < b.y() || (a.y() == b.y() && a.x() < b.x())) {
                    start = i;
                }
            }
            List<Point> poly = new ArrayList<>();
            for (int i = 0; i < pts.size(); i++) {
                Pt p = pts.get((start + i) % pts.size());
                poly.add(new Point(PrecisionModel.toMm(p.x()), PrecisionModel.toMm(p.y())));
            }
            double[] c = centroid(pts, f.twiceSignedArea);
            tmp.add(new Tmp(f, poly, f.twiceSignedArea / 2.0 / (PrecisionModel.UNITS_PER_MM * PrecisionModel.UNITS_PER_MM),
                    c[0], c[1]));
        }
        // Deterministic ordering: bottom-to-top rows, then left-to-right (centroids rounded to 1 mm).
        tmp.sort(Comparator.comparingLong((Tmp t) -> Math.round(t.cy))
                .thenComparingLong(t -> Math.round(t.cx)));
        Map<Face, Integer> index = new HashMap<>();
        for (int i = 0; i < tmp.size(); i++) {
            index.put(tmp.get(i).face, i);
        }
        List<FaceResult> faces = new ArrayList<>();
        for (int i = 0; i < tmp.size(); i++) {
            Tmp t = tmp.get(i);
            TreeSet<Integer> adjacent = new TreeSet<>();
            for (HalfEdge e : t.face.cycle) {
                Face other = e.twin.face;
                if (other != d.infinite && other != t.face) {
                    adjacent.add(index.get(other));
                }
            }
            faces.add(new FaceResult(i, t.polygon, t.area, t.cx, t.cy, List.copyOf(adjacent)));
        }
        double layoutArea = PrecisionModel.toMm(w) * PrecisionModel.toMm(h);
        double faceArea = faces.stream().mapToDouble(FaceResult::areaMm2).sum();
        int v = d.vertices.size();
        int e = d.edgeCount();
        int fCount = d.faces.size();
        ValidatedGeometry.Stats stats = new ValidatedGeometry.Stats(v, e, d.halfEdges.size(), fCount, faces.size(),
                v - e + fCount, layoutArea, faceArea, inputSegments, atomicSegments);
        return new ValidatedGeometry(PrecisionModel.toMm(w), PrecisionModel.toMm(h), faces, stats, warnings,
                fingerprint(w, h, faces));
    }

    private static double[] centroid(List<Pt> pts, long twiceArea) {
        double cx = 0;
        double cy = 0;
        for (int i = 0; i < pts.size(); i++) {
            Pt a = pts.get(i);
            Pt b = pts.get((i + 1) % pts.size());
            double cross = (double) a.x() * b.y() - (double) b.x() * a.y();
            cx += (a.x() + b.x()) * cross;
            cy += (a.y() + b.y()) * cross;
        }
        double k = 3.0 * twiceArea;
        return new double[]{PrecisionModel.toMm(Math.round(cx / k)), PrecisionModel.toMm(Math.round(cy / k))};
    }

    private static String fingerprint(long w, long h, List<FaceResult> faces) {
        StringBuilder sb = new StringBuilder().append(w).append('x').append(h);
        for (FaceResult f : faces) {
            sb.append('|');
            for (Point p : f.polygon()) {
                sb.append(PrecisionModel.quantize(p.x())).append(',').append(PrecisionModel.quantize(p.y())).append(';');
            }
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(sb.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    // ---------------------------------------------------------------- helpers

    private static GeometryRejectedException reject(int stage, String code, String message) {
        return new GeometryRejectedException(List.of(new GeometryError(stage, code, message)));
    }

    private static void failIfAny(List<GeometryError> errors) {
        if (!errors.isEmpty()) {
            throw new GeometryRejectedException(errors);
        }
    }
}
