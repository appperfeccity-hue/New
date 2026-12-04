package com.perfeccity.wallcraft.bomcalculation.internal.variance;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult.SkuTotal;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult.VarianceLine;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult.VarianceStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Variance reporting between two sets of totals. */
@Component
public class VarianceCalculator {

    public List<VarianceLine> variance(List<SkuTotal> reference, List<SkuTotal> actual) {
        Map<String, SkuTotal[]> joined = new TreeMap<>();
        reference.forEach(t -> joined.computeIfAbsent(key(t), k -> new SkuTotal[2])[0] = t);
        actual.forEach(t -> joined.computeIfAbsent(key(t), k -> new SkuTotal[2])[1] = t);
        List<VarianceLine> out = new ArrayList<>();
        joined.forEach((key, pair) -> {
            SkuTotal any = pair[0] != null ? pair[0] : pair[1];
            BigDecimal ref = pair[0] == null ? BigDecimal.ZERO : pair[0].quantity();
            BigDecimal act = pair[1] == null ? BigDecimal.ZERO : pair[1].quantity();
            BigDecimal delta = act.subtract(ref);
            BigDecimal percent = ref.signum() == 0 ? null
                    : delta.multiply(BigDecimal.valueOf(100)).divide(ref, 2, RoundingMode.HALF_UP);
            VarianceStatus status;
            if (pair[0] == null) {
                status = VarianceStatus.ADDED;
            } else if (pair[1] == null) {
                status = VarianceStatus.REMOVED;
            } else if (delta.signum() == 0) {
                status = VarianceStatus.MATCH;
            } else {
                status = delta.signum() > 0 ? VarianceStatus.INCREASED : VarianceStatus.DECREASED;
            }
            out.add(new VarianceLine(any.skuId(), any.unit(), ref.stripTrailingZeros(), act.stripTrailingZeros(),
                    delta.stripTrailingZeros(), percent, status));
        });
        return out;
    }

    private static String key(SkuTotal t) {
        return t.skuId() + "\u0000" + t.unit();
    }
}
