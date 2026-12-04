package com.perfeccity.wallcraft.tps.internal.validation;

import com.perfeccity.wallcraft.tps.api.TpsGenerationRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Technical input validation (BR-61). It checks that the request is complete and internally consistent; it never
 * makes the business decision to approve or protect an Actual BOM — that belongs to Project Truth.
 */
@Component
public class TpsRequestValidator {

    public List<String> validate(TpsGenerationRequest r) {
        List<String> v = new ArrayList<>();
        required(r.configurationDesignId(), "Project identity", v);
        required(r.sourceDesignId(), "Source Design reference", v);
        required(r.sourcePublicationReference(), "Publication reference", v);
        required(r.protectionReference(), "Actual BOM protection reference", v);
        if (r.protectedAt() == null) {
            v.add("Protection timestamp is missing");
        }
        if (r.layouts().isEmpty()) {
            v.add("Approved project configuration has no layouts");
        }
        r.layouts().forEach(l -> {
            if (l.actualWidthMm() == null || l.actualWidthMm().signum() <= 0
                    || l.actualHeightMm() == null || l.actualHeightMm().signum() <= 0) {
                v.add("Layout " + l.label() + " has no valid actual dimensions");
            }
        });
        if (r.protectedBom().isEmpty()) {
            v.add("Protected Actual BOM snapshot is empty");
        }
        r.protectedBom().forEach(line -> {
            if (line.quantity() == null || line.quantity().signum() <= 0) {
                v.add("BOM line " + line.lineNo() + " has no positive quantity");
            }
            required(line.skuId(), "BOM line " + line.lineNo() + " skuId", v);
        });
        return v;
    }

    private static void required(String value, String label, List<String> v) {
        if (value == null || value.isBlank()) {
            v.add(label + " is missing");
        }
    }
}
