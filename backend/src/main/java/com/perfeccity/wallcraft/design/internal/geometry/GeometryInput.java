package com.perfeccity.wallcraft.design.internal.geometry;

import java.util.List;

/**
 * Engine input: (A) the rectangular Layout boundary (width × height, mm, origin bottom-left) and (B) the
 * Designer-selected internal DXF dividing geometry (GR-30), expressed in DXF source units.
 *
 * @param unit    source unit of the primitives (ED-13 proposed: from $INSUNITS, millimetres when unitless)
 * @param originX source-unit X of the DXF point that maps to the Layout's bottom-left corner
 * @param originY source-unit Y of the DXF point that maps to the Layout's bottom-left corner
 */
public record GeometryInput(double layoutWidthMm, double layoutHeightMm, SourceUnit unit, double originX,
                            double originY, List<Primitive> primitives) {

    public GeometryInput {
        primitives = List.copyOf(primitives);
        if (unit == null) {
            unit = SourceUnit.MILLIMETRES;
        }
    }

    public enum SourceUnit {
        MILLIMETRES(1.0), CENTIMETRES(10.0), METRES(1000.0), INCHES(25.4), FEET(304.8);

        private final double mmPerUnit;

        SourceUnit(double mmPerUnit) {
            this.mmPerUnit = mmPerUnit;
        }

        public double mmPerUnit() {
            return mmPerUnit;
        }
    }

    /** Supported DXF entity kinds: LINE, LWPOLYLINE / POLYLINE, ARC (GR-31). */
    public sealed interface Primitive permits Line, Polyline, Arc {
        String sourceId();
    }

    public record Line(String sourceId, double x1, double y1, double x2, double y2) implements Primitive {
    }

    /** Polyline vertex; a non-zero bulge makes the segment to the next vertex a circular arc (approximated). */
    public record PolyVertex(double x, double y, double bulge) {
    }

    public record Polyline(String sourceId, List<PolyVertex> vertices, boolean closed) implements Primitive {
        public Polyline {
            vertices = List.copyOf(vertices);
        }
    }

    /** Circular arc, counter-clockwise from startDeg to endDeg (DXF convention). */
    public record Arc(String sourceId, double cx, double cy, double radius, double startDeg, double endDeg)
            implements Primitive {
    }
}
