package com.perfeccity.wallcraft.design.internal.geometry.dxf;

import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Arc;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Line;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.PolyVertex;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Polyline;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.SourceUnit;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal ASCII DXF reader for the MVP entity set: LINE, LWPOLYLINE, POLYLINE (with VERTEX / SEQEND) and ARC
 * (GR-31). Units come from the {@code $INSUNITS} header (ED-13 proposed); unitless drawings are read as millimetres.
 */
@Component
public class DxfParser {

    private record Group(int code, String value) {
    }

    public DxfDocument parse(byte[] content) {
        String text = new String(content, StandardCharsets.UTF_8).replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = text.split("\n", -1);
        List<Group> groups = new ArrayList<>();
        for (int i = 0; i + 1 < lines.length; i += 2) {
            String codeText = lines[i].trim();
            if (codeText.isEmpty()) {
                continue;
            }
            try {
                groups.add(new Group(Integer.parseInt(codeText), lines[i + 1].trim()));
            } catch (NumberFormatException e) {
                throw new DxfFormatException("Invalid DXF group code '" + codeText + "' at line " + (i + 1));
            }
        }

        SourceUnit unit = SourceUnit.MILLIMETRES;
        boolean unitDeclared = false;
        List<DxfDocument.DxfEntity> entities = new ArrayList<>();
        String section = null;
        int i = 0;
        while (i < groups.size()) {
            Group g = groups.get(i);
            if (g.code() == 0 && "SECTION".equals(g.value()) && i + 1 < groups.size() && groups.get(i + 1).code() == 2) {
                section = groups.get(i + 1).value();
                i += 2;
                continue;
            }
            if (g.code() == 0 && "ENDSEC".equals(g.value())) {
                section = null;
                i++;
                continue;
            }
            if ("HEADER".equals(section) && g.code() == 9 && "$INSUNITS".equals(g.value()) && i + 1 < groups.size()) {
                SourceUnit u = unitFor(groups.get(i + 1).value());
                if (u != null) {
                    unit = u;
                    unitDeclared = true;
                }
                i += 2;
                continue;
            }
            if ("ENTITIES".equals(section) && g.code() == 0) {
                String type = g.value();
                int end = nextEntity(groups, i + 1);
                List<Group> body = groups.subList(i + 1, end);
                if ("POLYLINE".equals(type)) {
                    // Collect VERTEX entities up to SEQEND.
                    List<List<Group>> vertices = new ArrayList<>();
                    int j = end;
                    while (j < groups.size() && groups.get(j).code() == 0 && "VERTEX".equals(groups.get(j).value())) {
                        int vend = nextEntity(groups, j + 1);
                        vertices.add(groups.subList(j + 1, vend));
                        j = vend;
                    }
                    if (j < groups.size() && groups.get(j).code() == 0 && "SEQEND".equals(groups.get(j).value())) {
                        j = nextEntity(groups, j + 1);
                    }
                    entities.add(polyline(entities.size(), body, vertices));
                    i = j;
                    continue;
                }
                entities.add(entity(entities.size(), type, body));
                i = end;
                continue;
            }
            i++;
        }
        return new DxfDocument(unit, unitDeclared, entities);
    }

    private static int nextEntity(List<Group> groups, int from) {
        int j = from;
        while (j < groups.size() && groups.get(j).code() != 0) {
            j++;
        }
        return j;
    }

    private static SourceUnit unitFor(String value) {
        return switch (value.trim()) {
            case "1" -> SourceUnit.INCHES;
            case "2" -> SourceUnit.FEET;
            case "4" -> SourceUnit.MILLIMETRES;
            case "5" -> SourceUnit.CENTIMETRES;
            case "6" -> SourceUnit.METRES;
            default -> null;
        };
    }

    private static DxfDocument.DxfEntity entity(int index, String type, List<Group> body) {
        String id = id(index, body);
        String layer = str(body, 8, "0");
        return switch (type) {
            case "LINE" -> {
                Line l = new Line(id, num(body, 10), num(body, 20), num(body, 11), num(body, 21));
                yield new DxfDocument.DxfEntity(id, type, layer, true, l,
                        new double[]{Math.min(l.x1(), l.x2()), Math.min(l.y1(), l.y2()), Math.max(l.x1(), l.x2()),
                                Math.max(l.y1(), l.y2())});
            }
            case "ARC" -> {
                Arc a = new Arc(id, num(body, 10), num(body, 20), num(body, 40), num(body, 50), num(body, 51));
                yield new DxfDocument.DxfEntity(id, type, layer, true, a,
                        new double[]{a.cx() - a.radius(), a.cy() - a.radius(), a.cx() + a.radius(), a.cy() + a.radius()});
            }
            case "LWPOLYLINE" -> {
                List<PolyVertex> vs = new ArrayList<>();
                double x = Double.NaN;
                for (Group g : body) {
                    switch (g.code()) {
                        case 10 -> x = parse(g.value());
                        case 20 -> vs.add(new PolyVertex(x, parse(g.value()), 0));
                        case 42 -> {
                            if (!vs.isEmpty()) {
                                PolyVertex last = vs.remove(vs.size() - 1);
                                vs.add(new PolyVertex(last.x(), last.y(), parse(g.value())));
                            }
                        }
                        default -> {
                        }
                    }
                }
                boolean closed = (((int) num(body, 70, 0)) & 1) == 1;
                Polyline p = new Polyline(id, vs, closed);
                yield new DxfDocument.DxfEntity(id, type, layer, vs.size() >= 2, vs.size() >= 2 ? p : null, bounds(vs));
            }
            default -> new DxfDocument.DxfEntity(id, type, layer, false, null, null);
        };
    }

    private static DxfDocument.DxfEntity polyline(int index, List<Group> body, List<List<Group>> vertices) {
        String id = id(index, body);
        List<PolyVertex> vs = new ArrayList<>();
        for (List<Group> v : vertices) {
            vs.add(new PolyVertex(num(v, 10), num(v, 20), num(v, 42, 0)));
        }
        boolean closed = (((int) num(body, 70, 0)) & 1) == 1;
        Polyline p = new Polyline(id, vs, closed);
        return new DxfDocument.DxfEntity(id, "POLYLINE", str(body, 8, "0"), vs.size() >= 2, vs.size() >= 2 ? p : null,
                bounds(vs));
    }

    private static double[] bounds(List<PolyVertex> vs) {
        if (vs.isEmpty()) {
            return null;
        }
        double[] b = {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (PolyVertex v : vs) {
            b[0] = Math.min(b[0], v.x());
            b[1] = Math.min(b[1], v.y());
            b[2] = Math.max(b[2], v.x());
            b[3] = Math.max(b[3], v.y());
        }
        return b;
    }

    private static String id(int index, List<Group> body) {
        String handle = str(body, 5, null);
        return handle != null ? "H" + handle : "E" + (index + 1);
    }

    private static String str(List<Group> body, int code, String fallback) {
        for (Group g : body) {
            if (g.code() == code) {
                return g.value();
            }
        }
        return fallback;
    }

    private static double num(List<Group> body, int code) {
        String v = str(body, code, null);
        if (v == null) {
            throw new DxfFormatException("Missing DXF group " + code);
        }
        return parse(v);
    }

    private static double num(List<Group> body, int code, double fallback) {
        String v = str(body, code, null);
        return v == null ? fallback : parse(v);
    }

    private static double parse(String v) {
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException e) {
            throw new DxfFormatException("Invalid DXF number '" + v + "'");
        }
    }

    public static class DxfFormatException extends RuntimeException {
        public DxfFormatException(String message) {
            super(message);
        }
    }

    /** Builds an engine input from selected entity ids. Unknown or unsupported ids are reported. */
    public static List<GeometryInput.Primitive> select(DxfDocument doc, List<String> ids, List<String> problems) {
        List<GeometryInput.Primitive> out = new ArrayList<>();
        for (String id : ids) {
            var match = doc.entities().stream().filter(e -> e.id().equals(id)).findFirst();
            if (match.isEmpty()) {
                problems.add("Entity " + id + " does not exist in the DXF");
            } else if (!match.get().supported()) {
                problems.add("Entity " + id + " of type " + match.get().type() + " is not supported (LINE, LWPOLYLINE, POLYLINE, ARC)");
            } else {
                out.add(match.get().primitive());
            }
        }
        return out;
    }
}
