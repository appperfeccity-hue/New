package com.perfeccity.wallcraft.infrastructure.internal.pdf;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.List;

/** OpenPDF-based implementation of the technical PDF rendering service. */
@Component
class OpenPdfRenderer implements PdfRenderingApi {

    private static final Color ACCENT = new Color(0x1f, 0x3a, 0x5f);
    private static final Color GRID = new Color(0xd0, 0xd7, 0xe1);
    private static final Color[] FILLS = {
            new Color(0xdb, 0xea, 0xfe), new Color(0xdc, 0xfc, 0xe7), new Color(0xfe, 0xf3, 0xc7),
            new Color(0xfc, 0xe7, 0xf3), new Color(0xe0, 0xe7, 0xff)};

    private final Font titleFont = new Font(Font.HELVETICA, 14, Font.BOLD, ACCENT);
    private final Font subtitleFont = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.DARK_GRAY);
    private final Font headingFont = new Font(Font.HELVETICA, 11, Font.BOLD, ACCENT);
    private final Font bodyFont = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.BLACK);
    private final Font keyFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.DARK_GRAY);
    private final Font headerCellFont = new Font(Font.HELVETICA, 8, Font.BOLD, Color.WHITE);
    private final Font cellFont = new Font(Font.HELVETICA, 8, Font.NORMAL, Color.BLACK);

    @Override
    public byte[] render(PdfDocumentSpec spec) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 40, 48);
        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            writer.setPageEvent(new Footer(spec.footer()));
            document.addTitle(spec.title());
            document.addCreator("Perfeccity WallCraft OS");
            document.open();

            com.lowagie.text.Paragraph title = new com.lowagie.text.Paragraph(spec.title(), titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            if (spec.subtitle() != null && !spec.subtitle().isBlank()) {
                com.lowagie.text.Paragraph subtitle = new com.lowagie.text.Paragraph(spec.subtitle(), subtitleFont);
                subtitle.setAlignment(Element.ALIGN_CENTER);
                subtitle.setSpacingAfter(8);
                document.add(subtitle);
            }
            for (Block block : spec.blocks()) {
                switch (block) {
                    case Heading h -> {
                        com.lowagie.text.Paragraph p = new com.lowagie.text.Paragraph(h.text(), headingFont);
                        p.setSpacingBefore(10);
                        p.setSpacingAfter(4);
                        document.add(p);
                    }
                    case PdfRenderingApi.Paragraph p -> {
                        com.lowagie.text.Paragraph para = new com.lowagie.text.Paragraph(p.text(), bodyFont);
                        para.setSpacingAfter(4);
                        document.add(para);
                    }
                    case KeyValues kv -> document.add(keyValues(kv));
                    case Table t -> document.add(table(t));
                    case Drawing d -> addDrawing(writer, document, d);
                }
            }
            document.close();
        } catch (DocumentException e) {
            throw new IllegalStateException("PDF rendering failed", e);
        }
        return out.toByteArray();
    }

    private PdfPTable keyValues(KeyValues kv) throws DocumentException {
        PdfPTable table = new PdfPTable(new float[]{1.2f, 2.8f});
        table.setWidthPercentage(100);
        for (KeyValue entry : kv.entries()) {
            PdfPCell key = new PdfPCell(new Phrase(entry.key(), keyFont));
            key.setBorderColor(GRID);
            key.setPadding(3);
            PdfPCell value = new PdfPCell(new Phrase(entry.value() == null ? "" : entry.value(), bodyFont));
            value.setBorderColor(GRID);
            value.setPadding(3);
            table.addCell(key);
            table.addCell(value);
        }
        return table;
    }

    private PdfPTable table(Table t) throws DocumentException {
        PdfPTable table = t.relativeWidths() != null && t.relativeWidths().length == t.headers().size()
                ? new PdfPTable(t.relativeWidths())
                : new PdfPTable(t.headers().size());
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        for (String header : t.headers()) {
            PdfPCell cell = new PdfPCell(new Phrase(header, headerCellFont));
            cell.setBackgroundColor(ACCENT);
            cell.setPadding(3);
            table.addCell(cell);
        }
        if (t.rows().isEmpty()) {
            PdfPCell cell = new PdfPCell(new Phrase("—", cellFont));
            cell.setColspan(t.headers().size());
            table.addCell(cell);
        }
        for (List<String> row : t.rows()) {
            for (int i = 0; i < t.headers().size(); i++) {
                String value = i < row.size() && row.get(i) != null ? row.get(i) : "";
                PdfPCell cell = new PdfPCell(new Phrase(value, cellFont));
                cell.setBorderColor(GRID);
                cell.setPadding(3);
                table.addCell(cell);
            }
        }
        return table;
    }

    private void addDrawing(PdfWriter writer, Document document, Drawing drawing) throws DocumentException {
        float maxWidth = document.right() - document.left();
        float maxHeight = 220;
        double scale = Math.min(maxWidth / drawing.widthMm(), maxHeight / drawing.heightMm());
        float w = (float) (drawing.widthMm() * scale);
        float h = (float) (drawing.heightMm() * scale);
        float pad = 16;
        PdfTemplate template = writer.getDirectContent().createTemplate(w + 2 * pad, h + 2 * pad);
        int fillIndex = 0;
        for (DrawingPolygon polygon : drawing.polygons()) {
            if (polygon.points().isEmpty()) {
                continue;
            }
            template.setColorFill(FILLS[fillIndex++ % FILLS.length]);
            template.setColorStroke(ACCENT);
            template.setLineWidth(0.8f);
            double cx = 0;
            double cy = 0;
            for (int i = 0; i < polygon.points().size(); i++) {
                double[] p = polygon.points().get(i);
                float x = (float) (pad + p[0] * scale);
                float y = (float) (pad + p[1] * scale);
                if (i == 0) {
                    template.moveTo(x, y);
                } else {
                    template.lineTo(x, y);
                }
                cx += p[0];
                cy += p[1];
            }
            template.closePathFillStroke();
            cx /= polygon.points().size();
            cy /= polygon.points().size();
            ColumnText.showTextAligned(template, Element.ALIGN_CENTER,
                    new Phrase(polygon.label(), keyFont), (float) (pad + cx * scale), (float) (pad + cy * scale), 0);
        }
        template.setColorStroke(Color.BLACK);
        template.setLineWidth(1.2f);
        template.rectangle(pad, pad, w, h);
        template.stroke();
        ColumnText.showTextAligned(template, Element.ALIGN_CENTER,
                new Phrase(String.format("%.0f mm", drawing.widthMm()), cellFont), pad + w / 2, 4, 0);
        ColumnText.showTextAligned(template, Element.ALIGN_CENTER,
                new Phrase(String.format("%.0f mm", drawing.heightMm()), cellFont), 8, pad + h / 2, 90);

        Image image = Image.getInstance(template);
        image.setAlignment(Element.ALIGN_CENTER);
        document.add(image);
        if (drawing.caption() != null) {
            com.lowagie.text.Paragraph caption = new com.lowagie.text.Paragraph(drawing.caption(), subtitleFont);
            caption.setAlignment(Element.ALIGN_CENTER);
            caption.setSpacingAfter(6);
            document.add(caption);
        }
    }

    private static final class Footer extends PdfPageEventHelper {
        private final String text;
        private final Font font = new Font(Font.HELVETICA, 7, Font.NORMAL, Color.GRAY);

        Footer(String text) {
            this.text = text == null ? "" : text;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            Rectangle page = document.getPageSize();
            ColumnText.showTextAligned(cb, Element.ALIGN_LEFT, new Phrase(text, font), document.left(), 24, 0);
            ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT,
                    new Phrase(new Chunk("Page " + writer.getPageNumber(), font)), page.getRight() - 36, 24, 0);
        }
    }

}
