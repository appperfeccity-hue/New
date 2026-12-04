package com.perfeccity.wallcraft.design.internal.geometry;

import com.perfeccity.wallcraft.design.internal.geometry.Dcel.Face;
import com.perfeccity.wallcraft.design.internal.geometry.Dcel.FaceType;
import com.perfeccity.wallcraft.design.internal.geometry.Dcel.HalfEdge;
import com.perfeccity.wallcraft.design.internal.geometry.Dcel.Vertex;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Stages 15–17 — DCEL structural validation (T1–T12, Euler), geometric validation (VR-10) and area / partition
 * validation (Stage A, VR-30). Every check is independent; area equality alone is never sufficient (VR-30).
 */
final class DcelValidator {

    private DcelValidator() {
    }

    static boolean onBoundary(HalfEdge e, long w, long h) {
        Pt a = e.origin.p;
        Pt b = e.destination().p;
        return (a.x() == 0 && b.x() == 0) || (a.x() == w && b.x() == w)
                || (a.y() == 0 && b.y() == 0) || (a.y() == h && b.y() == h);
    }

    /** Stage 15 — structural correctness. */
    static void validateStructure(Dcel d, long w, long h, List<GeometryError> errors) {
        Set<Vertex> vertexSet = new HashSet<>(d.vertices);
        for (HalfEdge e : d.halfEdges) {
            String id = "Half-Edge " + e.id;
            if (e.twin == null || e.twin == e || e.twin.twin != e) {
                errors.add(new GeometryError(15, "T1_TWIN_RECIPROCITY", id + ": twin relationship is not reciprocal"));
                continue;
            }
            if (e.origin == null || !vertexSet.contains(e.origin)) {
                errors.add(new GeometryError(15, "T2_ORIGIN", id + ": invalid origin"));
            }
            if (e.next == null) {
                errors.add(new GeometryError(15, "T4_NEXT", id + ": missing next"));
                continue;
            }
            if (e.prev == null) {
                errors.add(new GeometryError(15, "T5_PREV", id + ": missing prev"));
                continue;
            }
            if (e.destination() != e.next.origin || e.twin.origin != e.destination()) {
                errors.add(new GeometryError(15, "T3_DESTINATION", id + ": destination is inconsistent"));
            }
            if (e.next.prev != e || e.prev.next != e) {
                errors.add(new GeometryError(15, "T6_NEXT_PREV_RECIPROCITY", id + ": next/prev not reciprocal"));
            }
            if (e.face == null) {
                errors.add(new GeometryError(15, "T8_FACE_ASSIGNMENT", id + ": no incident face"));
                continue;
            }
            if (e.next.face != e.face) {
                errors.add(new GeometryError(15, "T9_FACE_INCIDENCE", id + ": next lies on a different face"));
            }
            boolean boundary = onBoundary(e, w, h);
            if (boundary) {
                boolean ok = (e.face.type == FaceType.BOUNDED) != (e.twin.face.type == FaceType.BOUNDED)
                        && (e.face == d.infinite || e.twin.face == d.infinite);
                if (!ok) {
                    errors.add(new GeometryError(15, "T11_EXTERIOR_INCIDENCE",
                            id + ": a Layout boundary edge must separate one bounded Face from the Infinite Face"));
                }
            } else if (e.face == e.twin.face || e.face == d.infinite || e.twin.face == d.infinite) {
                errors.add(new GeometryError(15, "T10_INTERNAL_INCIDENCE",
                        id + ": an internal edge must separate two different bounded Faces"));
            }
        }
        for (Vertex v : d.vertices) {
            if (v.outgoing == null || v.outgoing.origin != v) {
                errors.add(new GeometryError(15, "T12_VERTEX_OUTGOING", "Vertex " + v.id + " has no valid outgoing Half-Edge"));
            }
        }
        for (Face f : d.faces) {
            if (f.boundary == null || f.boundary.face != f || f.cycle.isEmpty()) {
                errors.add(new GeometryError(15, "T7_CLOSED_CYCLE", "Face " + f.id + " has no closed boundary cycle"));
                continue;
            }
            if (f.type == FaceType.BOUNDED) {
                Set<Vertex> seen = new HashSet<>();
                for (HalfEdge e : f.cycle) {
                    if (!seen.add(e.origin)) {
                        errors.add(new GeometryError(15, "T12_SIMPLE_CYCLE",
                                "Bounded face " + f.id + " boundary repeats vertex " + e.origin.p + " (GR-70)"));
                        break;
                    }
                }
            }
        }
        long infiniteFaces = d.faces.stream().filter(f -> f.type == FaceType.INFINITE).count();
        if (infiniteFaces != 1) {
            errors.add(new GeometryError(15, "T12_INFINITE_FACE", "Exactly one Infinite Face is required, found " + infiniteFaces));
        }
        // Euler characteristic for a connected planar subdivision: V − E + F = 2, E undirected (VR-20).
        int euler = d.vertices.size() - d.edgeCount() + d.faces.size();
        if (euler != 2) {
            errors.add(new GeometryError(15, "EULER_CHARACTERISTIC", "V − E + F = " + euler + ", expected 2"));
        }
        if (d.halfEdges.size() != 2 * d.edgeCount()) {
            errors.add(new GeometryError(15, "HALF_EDGE_COUNT", "H must equal 2E"));
        }
    }

    /** Stage 16 — geometric correctness (VR-10). */
    static void validateGeometry(Dcel d, List<Seg> atomic, long w, long h, List<GeometryError> errors) {
        for (Vertex v : d.vertices) {
            if (!PrecisionModel.inRange(v.p.x()) || !PrecisionModel.inRange(v.p.y())) {
                errors.add(new GeometryError(16, "COORDINATE_INVALID", "Vertex " + v.p + " is out of range"));
            }
            if (v.p.x() < 0 || v.p.x() > w || v.p.y() < 0 || v.p.y() > h) {
                errors.add(new GeometryError(16, "GEOMETRY_OUTSIDE_LAYOUT", "Vertex " + v.p + " lies outside the Layout"));
            }
        }
        Set<String> keys = new HashSet<>();
        for (Seg s : atomic) {
            if (s.zeroLength()) {
                errors.add(new GeometryError(16, "ZERO_LENGTH_EDGE", "Zero-length edge at " + s.a()));
            }
            if (!keys.add(Noder.key(s.canonical()))) {
                errors.add(new GeometryError(16, "DUPLICATE_EDGE", "Duplicate edge " + s.a() + " → " + s.b()));
            }
        }
        Noder.verifyPlanar(atomic).forEach(m -> errors.add(new GeometryError(16, "UNRESOLVED_INTERSECTION", m)));
    }

    /** Stage 17 — Stage A face area validation plus independent partition checks (VR-30). */
    static void validateAreaAndPartition(Dcel d, long w, long h, List<GeometryError> errors) {
        long layoutTwice = Math.multiplyExact(2L, Math.multiplyExact(w, h));
        long boundedTwice = 0;
        for (Face f : d.faces) {
            if (f.type == FaceType.BOUNDED) {
                if (f.twiceSignedArea <= 0) {
                    errors.add(new GeometryError(17, "FACE_AREA", "Bounded face " + f.id + " has non-positive area"));
                }
                boundedTwice = Math.addExact(boundedTwice, f.twiceSignedArea);
            }
        }
        double diffMm2 = Math.abs(boundedTwice - layoutTwice) / 2.0
                / (PrecisionModel.UNITS_PER_MM * PrecisionModel.UNITS_PER_MM);
        if (diffMm2 > PrecisionModel.AREA_TOLERANCE_MM2) {
            errors.add(new GeometryError(17, "PARTITION_AREA",
                    "Σ bounded Face area differs from the Layout area by " + diffMm2 + " mm² (gaps or overlaps)"));
        }
        if (d.infinite != null && Math.abs(-d.infinite.twiceSignedArea - layoutTwice) / 2.0
                / (PrecisionModel.UNITS_PER_MM * PrecisionModel.UNITS_PER_MM) > PrecisionModel.AREA_TOLERANCE_MM2) {
            errors.add(new GeometryError(17, "LAYOUT_COVERAGE",
                    "The exterior boundary does not enclose exactly the rectangular Layout"));
        }
        // Every bounded Face must be adjacent to another bounded Face or the Infinite Face through valid edges only.
        for (Face f : d.faces) {
            for (HalfEdge e : f.cycle) {
                if (e.twin.face == null) {
                    errors.add(new GeometryError(17, "ADJACENCY", "Face " + f.id + " has an edge without an opposite face"));
                }
            }
        }
    }
}
