package com.perfeccity.wallcraft.bomcalculation.internal.variance;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult.SkuTotal;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult.VarianceLine;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult.VarianceStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** BOM comparison reports variance only; inputs are never changed (S2 §7.5, AC-07). */
class VarianceCalculatorTest {

    private static SkuTotal t(String sku, int qty) {
        return new SkuTotal(sku, "PCS", BigDecimal.valueOf(qty), 1);
    }

    @Test
    void reportsEveryVarianceStatus() {
        List<SkuTotal> reference = new ArrayList<>(List.of(t("A", 10), t("B", 5), t("C", 2), t("D", 4)));
        List<SkuTotal> actual = new ArrayList<>(List.of(t("A", 10), t("B", 6), t("C", 1), t("E", 3)));
        List<SkuTotal> referenceCopy = List.copyOf(reference);
        List<SkuTotal> actualCopy = List.copyOf(actual);

        List<VarianceLine> lines = new VarianceCalculator().variance(reference, actual);

        assertThat(lines).extracting(VarianceLine::skuId, VarianceLine::status).containsExactly(
                org.assertj.core.groups.Tuple.tuple("A", VarianceStatus.MATCH),
                org.assertj.core.groups.Tuple.tuple("B", VarianceStatus.INCREASED),
                org.assertj.core.groups.Tuple.tuple("C", VarianceStatus.DECREASED),
                org.assertj.core.groups.Tuple.tuple("D", VarianceStatus.REMOVED),
                org.assertj.core.groups.Tuple.tuple("E", VarianceStatus.ADDED));
        assertThat(reference).isEqualTo(referenceCopy);
        assertThat(actual).isEqualTo(actualCopy);
    }
}
