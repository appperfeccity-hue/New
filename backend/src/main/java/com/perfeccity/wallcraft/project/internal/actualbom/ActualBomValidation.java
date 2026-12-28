package com.perfeccity.wallcraft.project.internal.actualbom;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationApi;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult;
import com.perfeccity.wallcraft.product.api.ProductSpecification;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Builds immutable Actual BOM / comparison input DTOs for the BOM Calculation capability. Results return here; the
 * project module decides to reject preparation or approval when violations are reported (BR-102, AC-44).
 */
@Component
public class ActualBomValidation {

    private final BomCalculationApi bomCalculation;

    public ActualBomValidation(BomCalculationApi bomCalculation) {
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
                            BigDecimal quantity, String unit, Integer primaryAnchorLineNo) {
    }

    public BomCalculationResult calculate(String label, List<LineInput> lines, Map<String, ProductSpecification> specs) {
        return bomCalculation.calculate(request(label, lines, specs));
    }

    public BomCalculationResult.VarianceReport compare(List<LineInput> reference, List<LineInput> actual,
                                                       Map<String, ProductSpecification> specs) {
        return bomCalculation.compare(request("Reference BOM", reference, specs), request("Actual BOM", actual, specs));
    }

    BomCalculationRequest request(String label, List<LineInput> lines, Map<String, ProductSpecification> specs) {
        List<BomCalculationRequest.Line> out = lines.stream().map(l -> {
            ProductSpecification spec = specs.get(l.skuId());
            Set<BomCalculationRequest.Classification> permitted = spec == null ? Set.of()
                    : spec.permittedClassifications().stream()
                    .map(p -> BomCalculationRequest.Classification.valueOf(p.name())).collect(Collectors.toSet());
            return new BomCalculationRequest.Line(String.valueOf(l.lineNo()), l.skuId(),
                    l.classification() == null ? null : BomCalculationRequest.Classification.valueOf(l.classification()),
                    spec != null && spec.installationProduct(), permitted,
                    spec == null || spec.primaryRole() == null ? null
                            : BomCalculationRequest.ProductRole.valueOf(spec.primaryRole().name()),
                    l.quantity(), l.unit(), l.layoutLabel(),
                    l.zoneLabel(), l.primaryAnchorLineNo() == null ? null : String.valueOf(l.primaryAnchorLineNo()));
        }).toList();
        return new BomCalculationRequest(label, out);
    }

    public static List<String> describe(BomCalculationResult result) {
        return result.violations().stream()
                .map(v -> (v.lineRef() != null ? "Line " + v.lineRef() + ": " : "") + v.message())
                .toList();
    }
}
