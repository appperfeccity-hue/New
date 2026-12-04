package com.perfeccity.wallcraft.bomcalculation.api;

/**
 * Deterministic BOM operations. Results return to the caller; neither BOM is mutated (S2 §22).
 */
public interface BomCalculationApi {

    /** Totals per SKU and unit, plus validation of the request. */
    BomCalculationResult calculate(BomCalculationRequest request);

    /** Validation only (BR-98, BR-100, BR-101, BR-90, BR-91, BR-96). Reports violations; modifies nothing. */
    BomCalculationResult validate(BomCalculationRequest request);

    /** Reference BOM vs Actual BOM comparison and variance report. */
    BomCalculationResult.VarianceReport compare(BomCalculationRequest reference, BomCalculationRequest actual);
}
