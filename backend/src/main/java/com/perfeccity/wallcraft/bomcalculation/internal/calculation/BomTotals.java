package com.perfeccity.wallcraft.bomcalculation.internal.calculation;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult.SkuTotal;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Deterministic aggregation of explicit quantities per SKU and unit. No quantity is ever derived from geometry and
 * no formula is introduced (S2 §7.5).
 */
@Component
public class BomTotals {

    public List<SkuTotal> totals(BomCalculationRequest request) {
        Map<String, BigDecimal> sums = new TreeMap<>();
        Map<String, Integer> counts = new TreeMap<>();
        for (BomCalculationRequest.Line line : request.lines()) {
            if (line.skuId() == null || line.quantity() == null) {
                continue;
            }
            String key = key(line.skuId(), line.unit());
            sums.merge(key, line.quantity(), BigDecimal::add);
            counts.merge(key, 1, Integer::sum);
        }
        List<SkuTotal> out = new ArrayList<>();
        sums.forEach((key, qty) -> {
            String[] parts = key.split("\u0000", -1);
            out.add(new SkuTotal(parts[0], parts[1], qty.stripTrailingZeros(), counts.get(key)));
        });
        return out;
    }

    public static String key(String skuId, String unit) {
        return skuId + "\u0000" + (unit == null ? "" : unit);
    }
}
