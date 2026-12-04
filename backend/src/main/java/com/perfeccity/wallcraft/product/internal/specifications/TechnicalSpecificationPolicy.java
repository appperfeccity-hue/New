package com.perfeccity.wallcraft.product.internal.specifications;

import com.perfeccity.wallcraft.product.api.ProductQueryApi.ParameterDefinition;
import com.perfeccity.wallcraft.product.internal.parameters.ParameterRegistry;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Applies the CPD contract to SKU technical specifications: every key must be a registered parameter whose
 * persistenceOwner is {@code product} (CPD-04, AC-23); derived parameters cannot be input (CPD-05, AC-21);
 * required parameters must be present and non-nullable parameters must have a value (CPD-02, CPD-03).
 * <p>
 * No derived-parameter formula is implemented: derivation formulas belong to the frozen CPD (G3), which has not been
 * supplied. Derived parameters are only protected from input (C-04).
 */
@Component
public class TechnicalSpecificationPolicy {

    public static final String SCOPE = "SKU_TECHNICAL_SPECIFICATION";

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
}
