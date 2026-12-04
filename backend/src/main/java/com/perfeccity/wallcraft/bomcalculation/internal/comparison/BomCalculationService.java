package com.perfeccity.wallcraft.bomcalculation.internal.comparison;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationApi;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult;
import com.perfeccity.wallcraft.bomcalculation.internal.calculation.BomTotals;
import com.perfeccity.wallcraft.bomcalculation.internal.validation.BomValidator;
import com.perfeccity.wallcraft.bomcalculation.internal.variance.VarianceCalculator;
import org.springframework.stereotype.Service;

import java.util.List;

/** Stateless implementation of the BOM Calculation API. Holds no BOM and persists nothing. */
@Service
public class BomCalculationService implements BomCalculationApi {

    private final BomTotals totals;
    private final BomValidator validator;
    private final VarianceCalculator variance;

    public BomCalculationService(BomTotals totals, BomValidator validator, VarianceCalculator variance) {
        this.totals = totals;
        this.validator = validator;
        this.variance = variance;
    }

    @Override
    public BomCalculationResult calculate(BomCalculationRequest request) {
        return new BomCalculationResult(request.bomLabel(), totals.totals(request), validator.validate(request));
    }

    @Override
    public BomCalculationResult validate(BomCalculationRequest request) {
        return new BomCalculationResult(request.bomLabel(), List.of(), validator.validate(request));
    }

    @Override
    public BomCalculationResult.VarianceReport compare(BomCalculationRequest reference, BomCalculationRequest actual) {
        return new BomCalculationResult.VarianceReport(reference.bomLabel(), actual.bomLabel(),
                variance.variance(totals.totals(reference), totals.totals(actual)));
    }
}
