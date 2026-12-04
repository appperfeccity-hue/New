package com.perfeccity.wallcraft.design.internal.geometry;

import java.util.List;

/**
 * Released output of the engine (stage 18). Exists only when every validation passed. Contains geometric Faces —
 * never business Zones, Placements, SKUs or BOM data (GR-01, GR-82).
 */
public record ValidatedGeometry(double widthMm, double heightMm, List<FaceResult> boundedFaces, Stats stats,
                                List<String> warnings, String fingerprint) {

    public ValidatedGeometry {
        boundedFaces = List.copyOf(boundedFaces);
        warnings = List.copyOf(warnings);
    }

    public record Point(double x, double y) {
    }

    /**
     * A bounded Face: one simple, counter-clockwise boundary cycle (GR-70). Adjacent faces exclude the Infinite
     * Face (S3 §11).
     */
    public record FaceResult(int index, List<Point> polygon, double areaMm2, double centroidX, double centroidY,
                             List<Integer> adjacentFaces) {
        public FaceResult {
            polygon = List.copyOf(polygon);
            adjacentFaces = List.copyOf(adjacentFaces);
        }
    }

    /** V, E (undirected), H = 2E, F (including the Infinite Face) and the Euler characteristic V − E + F. */
    public record Stats(int vertices, int edges, int halfEdges, int faces, int boundedFaces, int eulerCharacteristic,
                        double layoutAreaMm2, double boundedFaceAreaMm2, int inputSegments, int atomicSegments) {
    }
}
