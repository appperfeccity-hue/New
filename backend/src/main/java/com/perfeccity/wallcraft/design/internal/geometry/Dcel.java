package com.perfeccity.wallcraft.design.internal.geometry;

import java.util.ArrayList;
import java.util.List;

/**
 * Doubly Connected Edge List (S3 §4). Candidate data: it is never released before validation completes (GR-80).
 * One geometric Edge always corresponds to two directed Half-Edges (H = 2E).
 */
final class Dcel {

    enum FaceType { BOUNDED, INFINITE }

    static final class Vertex {
        final int id;
        final Pt p;
        /** One outgoing Half-Edge when degree &gt; 0. */
        HalfEdge outgoing;
        /** Outgoing Half-Edges sorted counter-clockwise (stage 10). */
        final List<HalfEdge> outgoingCcw = new ArrayList<>();

        Vertex(int id, Pt p) {
            this.id = id;
            this.p = p;
        }
    }

    static final class HalfEdge {
        final int id;
        final Vertex origin;
        HalfEdge twin;
        HalfEdge next;
        HalfEdge prev;
        Face face;

        HalfEdge(int id, Vertex origin) {
            this.id = id;
            this.origin = origin;
        }

        /** Destination(h) = Origin(h.twin). */
        Vertex destination() {
            return twin.origin;
        }
    }

    static final class Face {
        final int id;
        /** One Half-Edge of the face's single boundary cycle (ED-12 proposed: outerComponent ≡ boundaryHalfEdge). */
        HalfEdge boundary;
        FaceType type = FaceType.BOUNDED;
        long twiceSignedArea;
        final List<HalfEdge> cycle = new ArrayList<>();

        Face(int id) {
            this.id = id;
        }
    }

    final List<Vertex> vertices = new ArrayList<>();
    final List<HalfEdge> halfEdges = new ArrayList<>();
    final List<Face> faces = new ArrayList<>();
    Face infinite;

    int edgeCount() {
        return halfEdges.size() / 2;
    }
}
