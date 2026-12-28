package com.perfeccity.wallcraft.project.internal.quotation;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Heading;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.KeyValue;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.KeyValues;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Paragraph;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Table;
import com.perfeccity.wallcraft.project.internal.configuration.ProjectConfiguration;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * What Project gives the person who prepares the quotation outside the application (contract 5): products, final quantities
 * and units under one approval reference. It holds no price and is not stored.
 */
public final class QuotationList {

    public static final String TITLE = "PRODUCT LIST FOR QUOTATION — NO PRICES";

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'")
            .withZone(ZoneOffset.UTC);

    private QuotationList() {
    }

    /** @param totals the typed quantities of the approved lines, added up per product and unit */
    public static PdfRenderingApi.PdfDocumentSpec document(ProjectConfiguration p,
                                                           List<BomCalculationResult.SkuTotal> totals,
                                                           Map<String, String> names) {
        return new PdfRenderingApi.PdfDocumentSpec(TITLE, p.getConfigurationDesignId() + " · " + p.getName(), List.of(
                new KeyValues(List.of(
                        new KeyValue("Approval reference", p.getApprovalReference()),
                        new KeyValue("Approved", Objects.requireNonNullElse(p.getApprovedBy(), "") + " · "
                                + TS.format(p.getApprovedAt())),
                        new KeyValue("Project", p.getConfigurationDesignId() + " — " + p.getName()),
                        new KeyValue("Site", Objects.requireNonNullElse(p.getSiteName(), "")),
                        new KeyValue("Site address", Objects.requireNonNullElse(p.getSiteAddress(), "")))),
                new Heading("Products"),
                new Table(List.of("Product code", "Product", "Quantity", "Unit"), totals.stream()
                        .map(t -> List.of(t.skuId(), names.getOrDefault(t.skuId(), ""),
                                t.quantity().stripTrailingZeros().toPlainString(), t.unit())).toList(),
                        new float[]{2.4f, 4, 1, 0.8f}),
                new Paragraph("Quantities are final and include wastage. Do not add to them."),
                new Paragraph("State the approval reference in the quotation. If the project is reopened, this reference is no "
                        + "longer current and the quotation made from it is cancelled.")),
                "Perfeccity WallCraft OS · " + p.getApprovalReference());
    }
}
