package com.perfeccity.wallcraft.tps.internal.document;

import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Block;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Drawing;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.DrawingPolygon;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Heading;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.KeyValue;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.KeyValues;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Paragraph;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Table;
import com.perfeccity.wallcraft.tps.api.TpsGenerationApi;
import com.perfeccity.wallcraft.tps.api.TpsGenerationRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Assembles the Technical Production Specification: technical production and installation information only
 * (BR-62). It contains no commercial information (BR-63).
 */
@Component
public class TpsDocumentAssembler {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'")
            .withZone(ZoneOffset.UTC);

    public PdfRenderingApi.PdfDocumentSpec assemble(String documentId, TpsGenerationRequest r, Instant generatedAt) {
        List<Block> blocks = new ArrayList<>();
        blocks.add(new Paragraph("This document specifies the technical production and installation requirements of "
                + "the project below. It is a technical production document generated from a protected Actual BOM."));

        blocks.add(new Heading("1. Project identification"));
        blocks.add(new KeyValues(List.of(
                new KeyValue("TPS document", documentId),
                new KeyValue("Project configuration", r.configurationDesignId()),
                new KeyValue("Project", r.projectName()),
                new KeyValue("Site", text(r.siteName())),
                new KeyValue("Site address", text(r.siteAddress())),
                new KeyValue("Source design", r.sourceDesignId() + " — " + text(r.sourceDesignName())),
                new KeyValue("Source publication reference", r.sourcePublicationReference()),
                new KeyValue("Actual BOM approved", text(r.approvedBy()) + (r.approvedAt() == null ? "" : " · " + TS.format(r.approvedAt()))),
                new KeyValue("Actual BOM protection reference", r.protectionReference()),
                new KeyValue("Protected at", TS.format(r.protectedAt())),
                new KeyValue("Generated at", TS.format(generatedAt)))));

        blocks.add(new Heading("2. Wall layouts and zones (approved project configuration)"));
        for (TpsGenerationRequest.LayoutSpec l : r.layouts()) {
            double sx = ratio(l.actualWidthMm(), l.designWidthMm());
            double sy = ratio(l.actualHeightMm(), l.designHeightMm());
            List<DrawingPolygon> polygons = l.zones().stream()
                    .map(z -> new DrawingPolygon(z.label(), z.polygon().stream()
                            .map(p -> new double[]{p[0] * sx, p[1] * sy}).toList()))
                    .toList();
            blocks.add(new Drawing("Layout " + l.label() + " — actual " + mm(l.actualWidthMm()) + " × "
                    + mm(l.actualHeightMm()) + " mm (design " + mm(l.designWidthMm()) + " × " + mm(l.designHeightMm())
                    + " mm; zone boundaries shown proportionally)", l.actualWidthMm().doubleValue(),
                    l.actualHeightMm().doubleValue(), polygons));
            List<List<String>> rows = l.zones().stream().map(z -> List.of(z.label(),
                    sqm(z.areaMm2()), sqm(z.areaMm2().multiply(BigDecimal.valueOf(sx * sy)))
            )).toList();
            blocks.add(new Table(List.of("Zone", "Design area (m²)", "Actual area (m²)"), rows, new float[]{1, 2, 2}));
        }

        blocks.add(new Heading("3. Actual placements"));
        blocks.add(new Table(List.of("Layout", "Zone", "SKU", "Product", "Class", "Finish", "Position (mm)", "Notes"),
                r.placements().stream().map(p -> List.of(p.layoutLabel(), p.zoneLabel(), p.skuId(), text(p.productName()),
                        text(p.classification()), text(p.finish()),
                        p.xMm() == null ? "" : mm(p.xMm()) + ", " + mm(p.yMm()), text(p.notes()))).toList(),
                new float[]{0.8f, 0.8f, 2.4f, 2.6f, 1.1f, 1.2f, 1.4f, 1.8f}));

        blocks.add(new Heading("4. Protected Actual BOM"));
        blocks.add(new Table(List.of("Line", "SKU", "Description", "Class", "Quantity", "Unit", "Primary anchor", "Layout / Zone", "Notes"),
                r.protectedBom().stream().map(b -> List.of(String.valueOf(b.lineNo()), b.skuId(), text(b.description()),
                        b.classification() == null ? "Installation" : b.classification(),
                        b.quantity().stripTrailingZeros().toPlainString(), b.unit(),
                        b.primaryAnchorLineNo() == null ? "" : "Line " + b.primaryAnchorLineNo(),
                        (b.layoutLabel() == null ? "—" : b.layoutLabel()) + (b.zoneLabel() == null ? "" : " / " + b.zoneLabel()),
                        text(b.notes()))).toList(),
                new float[]{0.6f, 2.4f, 2.8f, 1.1f, 1, 0.8f, 1.1f, 1.1f, 1.6f}));

        blocks.add(new Heading("5. Product technical data"));
        blocks.add(new Table(List.of("SKU", "Product", "Dimensions", "Material", "Finish", "Installation", "Other"),
                r.products().stream().map(p -> List.of(p.skuId(), text(p.name()), text(p.dimensions()), text(p.material()),
                        text(p.finish()), text(p.installationMethod()), text(p.otherSpecifications()))).toList(),
                new float[]{2.2f, 2.4f, 1.8f, 1.2f, 1.2f, 1.6f, 2}));

        blocks.add(new Heading("6. Site adaptations"));
        if (r.siteAdaptations().isEmpty()) {
            blocks.add(new Paragraph("No site adaptations recorded."));
        } else {
            r.siteAdaptations().forEach(a -> blocks.add(new Paragraph("• " + a)));
        }

        blocks.add(new Heading("7. Installation notes"));
        blocks.add(new Paragraph("Verify the actual wall dimensions on site against Section 2 before cutting. "
                + "Install Primary panels first, then their anchored connectors and trims, followed by OPTION and ADD-ON "
                + "products as listed in Section 4. Apply installation products per the manufacturer's method in Section 5."));
        blocks.add(new Paragraph("This is a technical production document. It is not a commercial quotation and "
                + "contains no selling prices, labour charges, freight, discounts, margins, GST or payment details."));

        return new PdfRenderingApi.PdfDocumentSpec(TpsGenerationApi.OFFICIAL_TITLE,
                r.configurationDesignId() + " · " + r.projectName() + " · Protection " + r.protectionReference(),
                blocks, "Perfeccity WallCraft OS · " + documentId + " · " + TpsGenerationApi.OFFICIAL_TITLE);
    }

    private static double ratio(BigDecimal actual, BigDecimal design) {
        return design == null || design.signum() == 0 ? 1.0 : actual.doubleValue() / design.doubleValue();
    }

    private static String mm(BigDecimal v) {
        return v == null ? "" : v.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    private static String sqm(BigDecimal mm2) {
        return mm2.divide(BigDecimal.valueOf(1_000_000), 3, RoundingMode.HALF_UP).toPlainString();
    }

    private static String text(String s) {
        return Objects.requireNonNullElse(s, "");
    }
}
