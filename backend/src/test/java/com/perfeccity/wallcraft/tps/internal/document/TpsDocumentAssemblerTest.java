package com.perfeccity.wallcraft.tps.internal.document;

import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Block;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Drawing;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Heading;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.KeyValues;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Paragraph;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.PdfDocumentSpec;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi.Table;
import com.perfeccity.wallcraft.tps.api.TpsGenerationApi;
import com.perfeccity.wallcraft.tps.api.TpsGenerationRequest;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** TPS content (S2 §8.7, BR-62, BR-63, AC-06) and C-03 (no derived scaling of Zone geometry or area). */
class TpsDocumentAssemblerTest {

    private static final Pattern COMMERCIAL = Pattern.compile(
            "\\b(prices?|costs?|labou?r|freight|discounts?|margins?|gst|tax(es)?|payments?|amounts?|selling)\\b|₹",
            Pattern.CASE_INSENSITIVE);

    private static final List<double[]> ZONE = List.of(new double[]{0, 0}, new double[]{2000, 0},
            new double[]{2000, 2800}, new double[]{0, 2800});

    private static TpsGenerationRequest request() {
        Instant t = Instant.parse("2026-12-04T10:00:00Z");
        return new TpsGenerationRequest("PRJ-00001", "Project", "Site", "Address", "DSN-00001", "Design",
                "DSN-00001-P1", "consultant", t, "APPR-PRJ-00001-1", "PROT-PRJ-00001-1", t,
                List.of(new TpsGenerationRequest.LayoutSpec("A", BigDecimal.valueOf(4000), BigDecimal.valueOf(2800),
                        BigDecimal.valueOf(3000), BigDecimal.valueOf(2100),
                        new TpsGenerationRequest.WallSpec(BigDecimal.valueOf(3150), BigDecimal.valueOf(2175),
                                BigDecimal.valueOf(4200), BigDecimal.valueOf(2900), BigDecimal.valueOf(75), BigDecimal.ZERO),
                        List.of(new TpsGenerationRequest.ZoneSpec("Z1", BigDecimal.valueOf(5_600_000), ZONE,
                                new BigDecimal("1500.125"), BigDecimal.valueOf(2100))))),
                List.of(new TpsGenerationRequest.PlacementSpec("A", "Z1", "WPC-FLUTED-P160-WAL", "Panel", "PRIMARY",
                        "MATT", BigDecimal.valueOf(1000), BigDecimal.valueOf(1400), null)),
                List.of(new TpsGenerationRequest.BomLineSpec(1, "WPC-FLUTED-P160-WAL", "Panel", "PRIMARY",
                        BigDecimal.TEN, "PCS", null, "A", "Z1", null)),
                List.of("OBSTRUCTION: switchboard"),
                List.of(new TpsGenerationRequest.ProductSpec("WPC-FLUTED-P160-WAL", "Panel", "160 × 2800", "WPC",
                        "MATT", "Clip", null)), true);
    }

    private final PdfDocumentSpec spec = new TpsDocumentAssembler().assemble("TPS-1", request(), Instant.now());

    private static List<String> texts(PdfDocumentSpec s) {
        List<String> out = new ArrayList<>(List.of(s.title(), s.subtitle(), s.footer()));
        for (Block b : s.blocks()) {
            switch (b) {
                case Heading h -> out.add(h.text());
                case Paragraph p -> out.add(p.text());
                case KeyValues kv -> kv.entries().forEach(e -> {
                    out.add(e.key());
                    out.add(e.value());
                });
                case Table t -> {
                    out.addAll(t.headers());
                    t.rows().forEach(out::addAll);
                }
                case Drawing d -> out.add(d.caption());
            }
        }
        return out;
    }

    @Test
    void titleIsTheExactOfficialTitle() {
        assertThat(spec.title()).isEqualTo(TpsGenerationApi.OFFICIAL_TITLE)
                .isEqualTo("TECHNICAL PRODUCTION SPECIFICATION — NOT A COMMERCIAL QUOTATION");
    }

    @Test
    void containsNoCommercialContentOutsideTheExclusionStatement() {
        List<String> offending = texts(spec).stream()
                .filter(t -> t != null && !t.startsWith("This is a technical production document. It is not a commercial quotation"))
                .filter(t -> !t.equals(TpsGenerationApi.OFFICIAL_TITLE) && !t.contains(TpsGenerationApi.OFFICIAL_TITLE))
                .filter(t -> COMMERCIAL.matcher(t).find())
                .toList();
        assertThat(offending).isEmpty();
    }

    @Test
    void requestContractHasNoCommercialField() {
        List<String> names = new ArrayList<>();
        for (RecordComponent c : TpsGenerationRequest.class.getRecordComponents()) {
            names.add(c.getName());
        }
        for (Class<?> nested : TpsGenerationRequest.class.getDeclaredClasses()) {
            if (nested.isRecord()) {
                for (RecordComponent c : nested.getRecordComponents()) {
                    names.add(c.getName());
                }
            }
        }
        // Split camelCase so that a field such as unitPrice is detected.
        assertThat(names).isNotEmpty().noneMatch(n -> COMMERCIAL.matcher(
                n.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase(Locale.ROOT)).find());
    }

    @Test
    void zoneGeometryIsDrawnUnscaledAtPublishedDimensions() {
        Drawing drawing = spec.blocks().stream().filter(Drawing.class::isInstance).map(Drawing.class::cast)
                .findFirst().orElseThrow();
        assertThat(drawing.widthMm()).isEqualTo(4000);
        assertThat(drawing.heightMm()).isEqualTo(2800);
        assertThat(drawing.polygons().get(0).points()).usingRecursiveComparison().isEqualTo(ZONE);
    }

    @Test
    void noActualZoneAreaIsDerived() {
        List<String> all = texts(spec);
        assertThat(all).noneMatch(t -> t != null && t.toLowerCase(Locale.ROOT).contains("actual area"));
        // The stated actual dimensions are reported as recorded, not used for any derivation.
        assertThat(all).contains("Layout size in this project (mm)", "3000 × 2100", "Customer's wall (mm)", "3150 × 2175",
                "4200 × 2900", "75 from the wall's left edge, 0 from the floor", "APPR-PRJ-00001-1");
        Table zones = spec.blocks().stream().filter(Table.class::isInstance).map(Table.class::cast)
                .filter(t -> t.headers().get(0).equals("Zone")).findFirst().orElseThrow();
        assertThat(zones.headers()).containsExactly("Zone", "Published size (mm)", "Size in this project (mm)",
                "Published area (m²)");
        assertThat(zones.rows()).containsExactly(List.of("Z1", "2000 × 2800", "1500.1 × 2100", "5.600"));
    }
}
