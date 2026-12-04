package com.perfeccity.wallcraft.infrastructure.api;

import java.util.List;

/**
 * Technical PDF rendering service. It renders a neutral document specification; it does not know what
 * the document means and makes no business decision.
 */
public interface PdfRenderingApi {

    byte[] render(PdfDocumentSpec spec);

    record PdfDocumentSpec(String title, String subtitle, List<Block> blocks, String footer) {
        public PdfDocumentSpec {
            blocks = List.copyOf(blocks);
        }
    }

    sealed interface Block permits Heading, Paragraph, KeyValues, Table, Drawing {
    }

    record Heading(String text) implements Block {
    }

    record Paragraph(String text) implements Block {
    }

    record KeyValue(String key, String value) {
    }

    record KeyValues(List<KeyValue> entries) implements Block {
        public KeyValues {
            entries = List.copyOf(entries);
        }
    }

    record Table(List<String> headers, List<List<String>> rows, float[] relativeWidths) implements Block {
        public Table {
            headers = List.copyOf(headers);
            rows = rows.stream().map(List::copyOf).toList();
        }
    }

    /** A dimensioned 2D drawing of a rectangle subdivided into labelled polygons (units: millimetres). */
    record Drawing(String caption, double widthMm, double heightMm, List<DrawingPolygon> polygons) implements Block {
        public Drawing {
            polygons = List.copyOf(polygons);
        }
    }

    record DrawingPolygon(String label, List<double[]> points) {
        public DrawingPolygon {
            points = List.copyOf(points);
        }
    }
}
