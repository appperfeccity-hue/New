package com.perfeccity.wallcraft.design.internal.referencebom;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationApi;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult;
import com.perfeccity.wallcraft.product.api.ProductSpecification;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Builds the immutable Reference BOM input DTO and asks the BOM Calculation capability to validate it. The design
 * module — the owner — decides to reject the save when violations are reported (BR-102, AC-43).
 */
@Component
public class ReferenceBomValidation {

    private final BomCalculationApi bomCalculation;

    public ReferenceBomValidation(BomCalculationApi bomCalculation) {
        this.bomCalculation = bomCalculation;
    }

    /** The classification names accepted on a BOM line, as defined by the BOM Calculation input contract. */
    public static final java.util.List<String> KNOWN_CLASSIFICATIONS = java.util.Arrays.stream(
            BomCalculationRequest.Classification.values()).map(Enum::name).toList();

    /** True for a null classification (decided later by validation) or an exact, known classification name. */
    public static boolean isKnownClassification(String classification) {
        return classification == null || KNOWN_CLASSIFICATIONS.contains(classification);
    }

    public record LineInput(int lineNo, String layoutLabel, String zoneLabel, String skuId, String classification,
                            java.math.BigDecimal quantity, String unit, Integer primaryAnchorLineNo) {
    }

    public BomCalculationResult calculate(String designId, List<LineInput> lines, Map<String, ProductSpecification> specs) {
        return bomCalculation.calculate(request(designId, lines, specs));
    }

    BomCalculationRequest request(String designId, List<LineInput> lines, Map<String, ProductSpecification> specs) {
        Function<String, BomCalculationRequest.Classification> cls = c -> c == null ? null
                : BomCalculationRequest.Classification.valueOf(c);
        List<BomCalculationRequest.Line> out = lines.stream().map(l -> {
            ProductSpecification spec = specs.get(l.skuId());
            return new BomCalculationRequest.Line(String.valueOf(l.lineNo()), l.skuId(), cls.apply(l.classification()),
                    spec != null && spec.installationProduct(),
                    spec == null ? java.util.Set.of() : spec.permittedClassifications().stream()
                            .map(p -> BomCalculationRequest.Classification.valueOf(p.name())).collect(Collectors.toSet()),
                    spec == null || spec.primaryRole() == null ? null
                            : BomCalculationRequest.ProductRole.valueOf(spec.primaryRole().name()),
                    l.quantity(), l.unit(), l.layoutLabel(), l.zoneLabel(),
                    l.primaryAnchorLineNo() == null ? null : String.valueOf(l.primaryAnchorLineNo()));
        }).toList();
        return new BomCalculationRequest("Reference BOM " + designId, out);
    }

    public static List<String> describe(BomCalculationResult result) {
        return result.violations().stream()
                .map(v -> (v.lineRef() != null ? "Line " + v.lineRef() + ": " : "") + v.message())
                .toList();
    }
}
