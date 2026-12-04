package com.perfeccity.wallcraft.design.internal.geometry;

import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Arc;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Line;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.PolyVertex;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Polyline;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Primitive;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.SourceUnit;
import com.perfeccity.wallcraft.design.internal.geometry.ValidatedGeometry.FaceResult;
import com.perfeccity.wallcraft.design.internal.geometry.ValidatedGeometry.Point;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

/** Geometry engine test cases (S3 §17, §14.4): normal, boundary, degenerate and invalid configurations. */
class GeometryEngineTest {

    private static final double W = 4000;
    private static final double H = 2800;
    private final GeometryEngine engine = new GeometryEngine();

    private ValidatedGeometry run(Primitive... primitives) {
        return engine.process(new GeometryInput(W, H, SourceUnit.MILLIMETRES, 0, 0, List.of(primitives)));
    }

    private static Line line(String id, double x1, double y1, double x2, double y2) {
        return new Line(id, x1, y1, x2, y2);
    }

    private static void assertValidSubdivision(ValidatedGeometry g, int boundedFaces) {
        ValidatedGeometry.Stats s = g.stats();
        assertThat(s.boundedFaces()).isEqualTo(boundedFaces);
        assertThat(s.faces()).isEqualTo(boundedFaces + 1);
        assertThat(s.eulerCharacteristic()).as("V - E + F").isEqualTo(2);
        assertThat(s.vertices() - s.edges() + s.faces()).isEqualTo(2);
        assertThat(s.halfEdges()).as("H = 2E").isEqualTo(2 * s.edges());
        assertThat(s.boundedFaceAreaMm2()).isCloseTo(s.layoutAreaMm2(), within(PrecisionModel.AREA_TOLERANCE_MM2));
        for (FaceResult f : g.boundedFaces()) {
            assertThat(shoelace(f.polygon())).as("bounded face is CCW").isPositive();
            assertThat(shoelace(f.polygon())).isCloseTo(f.areaMm2(), within(1e-6));
            assertThat(f.polygon()).doesNotHaveDuplicates();
            for (Point p : f.polygon()) {
                assertThat(p.x()).isBetween(0.0, g.widthMm());
                assertThat(p.y()).isBetween(0.0, g.heightMm());
            }
        }
    }

    static double shoelace(List<Point> poly) {
        double a = 0;
        for (int i = 0; i < poly.size(); i++) {
            Point p = poly.get(i);
            Point q = poly.get((i + 1) % poly.size());
            a += p.x() * q.y() - q.x() * p.y();
        }
        return a / 2;
    }

    private static List<String> codes(Throwable t) {
        return ((GeometryRejectedException) t).errors().stream().map(GeometryError::code).toList();
    }

    @Nested
    @DisplayName("Normal configurations")
    class Normal {

        @Test
        void rectangularLayoutWithoutDividersIsOneFace() {
            ValidatedGeometry g = run();
            assertValidSubdivision(g, 1);
            assertThat(g.stats().vertices()).isEqualTo(4);
            assertThat(g.stats().edges()).isEqualTo(4);
            assertThat(g.boundedFaces().get(0).areaMm2()).isEqualTo(W * H);
            assertThat(g.boundedFaces().get(0).polygon().get(0)).isEqualTo(new Point(0, 0));
        }

        @Test
        void verticalDividerProducesTwoFacesSharingAnEdge() {
            ValidatedGeometry g = run(line("L1", 1500, 0, 1500, 2800));
            assertValidSubdivision(g, 2);
            assertThat(g.boundedFaces().get(0).areaMm2()).isEqualTo(1500 * H);
            assertThat(g.boundedFaces().get(1).areaMm2()).isEqualTo(2500 * H);
            assertThat(g.boundedFaces().get(0).adjacentFaces()).containsExactly(1);
            assertThat(g.boundedFaces().get(1).adjacentFaces()).containsExactly(0);
        }

        @Test
        void properCrossingCreatesSharedDegreeFourVertex() {
            ValidatedGeometry g = run(line("V", 2000, 0, 2000, 2800), line("H", 0, 1400, 4000, 1400));
            assertValidSubdivision(g, 4);
            assertThat(g.stats().vertices()).isEqualTo(9);
            assertThat(g.stats().edges()).isEqualTo(12);
            // Opposite quadrants are not adjacent: adjacency is via shared edges only.
            FaceResult bottomLeft = g.boundedFaces().get(0);
            assertThat(bottomLeft.adjacentFaces()).hasSize(2);
        }

        @Test
        void tJunctionCreatesSharedDegreeThreeVertex() {
            ValidatedGeometry g = run(line("V", 2000, 0, 2000, 2800), line("H", 0, 1400, 2000, 1400));
            assertValidSubdivision(g, 3);
        }

        @Test
        void openLwPolylineStaircase() {
            Polyline stairs = new Polyline("P1", List.of(new PolyVertex(1000, 0, 0), new PolyVertex(1000, 1400, 0),
                    new PolyVertex(3000, 1400, 0), new PolyVertex(3000, 2800, 0)), false);
            ValidatedGeometry g = run(stairs);
            assertValidSubdivision(g, 2);
        }

        @Test
        void arcIsApproximatedAndSubdivides() {
            Arc arc = new Arc("A1", 2000, 0, 1000, 0, 180);
            ValidatedGeometry g = run(arc);
            assertValidSubdivision(g, 2);
            double semicircle = Math.PI * 1000 * 1000 / 2;
            double smaller = Math.min(g.boundedFaces().get(0).areaMm2(), g.boundedFaces().get(1).areaMm2());
            assertThat(smaller).isCloseTo(semicircle, within(semicircle * 0.01));
        }

        @Test
        void polylineBulgeArcIsApproximated() {
            // Quarter-circle bulge from bottom edge to left edge: bulge = tan(90°/4).
            Polyline p = new Polyline("PB", List.of(new PolyVertex(1000, 0, Math.tan(Math.toRadians(22.5))),
                    new PolyVertex(0, 1000, 0)), false);
            ValidatedGeometry g = run(p);
            assertValidSubdivision(g, 2);
        }

        @Test
        void diagonalsWithRationalIntersectionAreQuantizedOnce() {
            ValidatedGeometry g = run(line("D1", 0, 0, 4000, 2800), line("D2", 0, 1000, 4000, 0));
            assertValidSubdivision(g, 4);
        }

        @Test
        void unitConversionAndOriginTranslation() {
            // Centimetre DXF whose Layout corner sits at (100, 50) cm.
            GeometryInput in = new GeometryInput(W, H, SourceUnit.CENTIMETRES, 100, 50,
                    List.of(new Line("L1", 300, 50, 300, 330)));
            ValidatedGeometry g = engine.process(in);
            assertValidSubdivision(g, 2);
            assertThat(g.boundedFaces().get(0).areaMm2()).isEqualTo(2000 * H);
        }

        @Test
        void fiveZonesFromFourVerticalDividers() {
            ValidatedGeometry g = run(line("1", 800, 0, 800, 2800), line("2", 1600, 0, 1600, 2800),
                    line("3", 2400, 0, 2400, 2800), line("4", 3200, 0, 3200, 2800));
            assertValidSubdivision(g, 5);
            assertThat(g.boundedFaces()).extracting(FaceResult::centroidX).isSorted();
        }
    }

    @Nested
    @DisplayName("Degenerate configurations")
    class Degenerate {

        @Test
        void collinearOverlapIsResolved() {
            ValidatedGeometry g = run(line("A", 2000, 0, 2000, 2000), line("B", 2000, 1000, 2000, 2800));
            assertValidSubdivision(g, 2);
            assertThat(g.warnings()).anyMatch(w -> w.contains("collinear overlap"));
        }

        @Test
        void duplicateSegmentsAreRemoved() {
            ValidatedGeometry g = run(line("A", 2000, 0, 2000, 2800), line("B", 2000, 2800, 2000, 0));
            assertValidSubdivision(g, 2);
            assertThat(g.warnings()).anyMatch(w -> w.contains("duplicate"));
        }

        @Test
        void dividerOnTheBoundaryIsMergedWithTheBoundary() {
            ValidatedGeometry g = run(line("B", 0, 0, 4000, 0));
            assertValidSubdivision(g, 1);
        }

        @Test
        void nearlyCoincidentEndpointsShareOneVertexUnderThePrecisionModel() {
            ValidatedGeometry g = run(line("A", 2000, 0, 2000, 1400.0002), line("B", 2000.0003, 1400, 2000, 2800),
                    line("C", 0, 1400, 2000.0001, 1399.9999));
            assertValidSubdivision(g, 3);
        }

        @Test
        void multipleSegmentsMeetingAtOnePoint() {
            ValidatedGeometry g = run(line("A", 0, 0, 2000, 1400), line("B", 4000, 0, 2000, 1400),
                    line("C", 2000, 2800, 2000, 1400));
            assertValidSubdivision(g, 3);
        }

        @Test
        void repeatedPolylineVertexIsDroppedWithWarning() {
            Polyline p = new Polyline("P", List.of(new PolyVertex(2000, 0, 0), new PolyVertex(2000, 1000, 0),
                    new PolyVertex(2000, 1000, 0), new PolyVertex(2000, 2800, 0)), false);
            ValidatedGeometry g = run(p);
            assertValidSubdivision(g, 2);
            assertThat(g.warnings()).anyMatch(w -> w.contains("Repeated vertex"));
        }
    }

    @Nested
    @DisplayName("Invalid configurations — complete candidate rejection")
    class Invalid {

        @Test
        void geometryOutsideTheLayoutIsRejectedNotClipped() {
            assertThatThrownBy(() -> run(line("X", 2000, -100, 2000, 2800)))
                    .isInstanceOf(GeometryRejectedException.class)
                    .satisfies(t -> assertThat(codes(t)).contains("GEOMETRY_OUTSIDE_LAYOUT"));
        }

        @Test
        void danglingEdgeIsRejected() {
            assertThatThrownBy(() -> run(line("D", 2000, 0, 2000, 1000)))
                    .satisfies(t -> assertThat(codes(t)).contains("DANGLING_EDGE"));
        }

        @Test
        void floatingClosedShapeIsRejectedAsDisconnected() {
            Polyline hole = new Polyline("H", List.of(new PolyVertex(1000, 1000, 0), new PolyVertex(2000, 1000, 0),
                    new PolyVertex(2000, 2000, 0), new PolyVertex(1000, 2000, 0)), true);
            assertThatThrownBy(() -> run(hole)).satisfies(t -> assertThat(codes(t)).contains("DISCONNECTED_COMPONENT"));
        }

        @Test
        void zeroLengthLineIsRejected() {
            assertThatThrownBy(() -> run(line("Z", 100, 100, 100, 100)))
                    .satisfies(t -> assertThat(codes(t)).contains("ZERO_LENGTH_SEGMENT"));
        }

        @Test
        void invalidLayoutIsRejected() {
            assertThatThrownBy(() -> engine.process(new GeometryInput(0, 2800, SourceUnit.MILLIMETRES, 0, 0, List.of())))
                    .satisfies(t -> assertThat(codes(t)).contains("LAYOUT_INVALID"));
        }

        @Test
        void nonFiniteCoordinateIsRejected() {
            assertThatThrownBy(() -> run(line("N", Double.NaN, 0, 100, 2800)))
                    .satisfies(t -> assertThat(codes(t)).contains("COORDINATE_INVALID"));
        }

        @Test
        void duplicateEntityIdsAreRejected() {
            assertThatThrownBy(() -> run(line("A", 1000, 0, 1000, 2800), line("A", 2000, 0, 2000, 2800)))
                    .satisfies(t -> assertThat(codes(t)).contains("PRIMITIVE_INVALID"));
        }
    }

    @Test
    @DisplayName("AC-16: the same input produces identical output, independent of entity order")
    void deterministic() {
        List<Primitive> primitives = new ArrayList<>(List.of(line("V", 2000, 0, 2000, 2800),
                line("H", 0, 1400, 4000, 1400), new Arc("A", 0, 0, 800, 0, 90)));
        ValidatedGeometry first = engine.process(new GeometryInput(W, H, SourceUnit.MILLIMETRES, 0, 0, primitives));
        ValidatedGeometry second = engine.process(new GeometryInput(W, H, SourceUnit.MILLIMETRES, 0, 0, primitives));
        Collections.reverse(primitives);
        ValidatedGeometry reversed = engine.process(new GeometryInput(W, H, SourceUnit.MILLIMETRES, 0, 0, primitives));
        assertThat(second).isEqualTo(first);
        assertThat(reversed.fingerprint()).isEqualTo(first.fingerprint());
        assertThat(reversed.boundedFaces()).isEqualTo(first.boundedFaces());
    }
}
