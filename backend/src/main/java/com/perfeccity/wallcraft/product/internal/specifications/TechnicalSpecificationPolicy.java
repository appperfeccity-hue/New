package com.perfeccity.wallcraft.product.internal.specifications;

import com.perfeccity.wallcraft.product.api.ProductQueryApi.ParameterDefinition;
import com.perfeccity.wallcraft.product.internal.parameters.ParameterRegistry;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Applies the CPD contract to SKU technical specifications: every key must be a registered parameter whose
 * persistenceOwner is {@code product} (CPD-04, AC-23); derived parameters cannot be input (CPD-05, AC-21);
 * required parameters must be present and non-nullable parameters must have a value (CPD-02, CPD-03).
 */
@Component
public class TechnicalSpecificationPolicy {

    public static final String SCOPE = "SKU_TECHNICAL_SPECIFICATION";
    public static final String PANEL_AREA_SQM = "PANEL_AREA_SQM";

    private final ParameterRegistry registry;

    public TechnicalSpecificationPolicy(ParameterRegistry registry) {
        this.registry = registry;
    }

    public List<String> validateInput(Map<String, String> specs) {
        List<String> violations = new ArrayList<>();
        for (Map.Entry<String, String> e : specs.entrySet()) {
            var def = registry.find(e.getKey());
            if (def.isEmpty()) {
                violations.add("Unknown CPD parameter '" + e.getKey() + "'");
                continue;
            }
            ParameterDefinition d = def.get();
            if (!"product".equals(d.persistenceOwner())) {
                violations.add("Parameter '" + d.code() + "' is persisted by '" + d.persistenceOwner()
                        + "', not by product (CPD-04)");
            } else if (d.derived()) {
                violations.add("Parameter '" + d.code() + "' is derived and cannot be input directly (CPD-05)");
            } else if (d.control()) {
                violations.add("Parameter '" + d.code() + "' is a workflow control parameter, not a specification");
            } else if ((e.getValue() == null || e.getValue().isBlank()) && !d.nullable()) {
                violations.add("Parameter '" + d.code() + "' must not be empty (CPD-03)");
            }
        }
        for (ParameterDefinition d : registry.ownedBy("product", SCOPE)) {
            if (d.required() && !d.derived() && !specs.containsKey(d.code())) {
                violations.add("Required parameter '" + d.code() + "' is missing (CPD-02)");
            }
        }
        return violations;
    }

    /** Stored inputs plus derived values computed by Product Truth (never input). */
    public Map<String, String> withDerived(Map<String, String> stored, BigDecimal widthMm, BigDecimal heightMm) {
        Map<String, String> out = new LinkedHashMap<>(stored);
        if (widthMm != null && heightMm != null && registry.find(PANEL_AREA_SQM).isPresent()) {
            out.put(PANEL_AREA_SQM, widthMm.multiply(heightMm)
                    .divide(BigDecimal.valueOf(1_000_000), 4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString());
        }
        return out;
    }
}
