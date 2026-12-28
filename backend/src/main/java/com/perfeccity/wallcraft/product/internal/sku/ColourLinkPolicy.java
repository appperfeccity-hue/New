package com.perfeccity.wallcraft.product.internal.sku;

import com.perfeccity.wallcraft.product.api.ProductClearance;
import com.perfeccity.wallcraft.product.internal.attributes.SkuAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Two SKUs are colours of one product only when Admin links them and every recorded fact except colour, finish, name
 * and description agrees. The policy only rejects a link; it never creates one or changes an attribute.
 */
public final class ColourLinkPolicy {

    private ColourLinkPolicy() {
    }

    /** Reasons why a SKU with these attributes cannot be a colour of the same product as {@code other}. */
    public static List<String> differences(String familyCode, SkuAttributes a, Sku other) {
        List<String> d = new ArrayList<>();
        differ("product family", familyCode.equals(other.getFamilyCode()), d);
        differ("width", same(a.widthMm(), other.getWidthMm()), d);
        differ("height", same(a.heightMm(), other.getHeightMm()), d);
        differ("thickness", same(a.thicknessMm(), other.getThicknessMm()), d);
        differ("coverage", same(a.coverageSqm(), other.getCoverageSqm()), d);
        differ("unit of measure", Objects.equals(a.unitOfMeasure(), other.getUnitOfMeasure()), d);
        differ("material", Objects.equals(a.material(), other.getMaterial()), d);
        differ("installation product setting", a.installationProduct() == other.isInstallationProduct(), d);
        differ("BOM classification", a.permittedClassifications().equals(other.getPermittedClassifications()), d);
        // A fact that one of the two has not recorded yet is not a contradiction.
        differ("Product Role", a.primaryRole() == null || other.getPrimaryRole() == null
                || a.primaryRole() == other.getPrimaryRole(), d);
        differ("clearance", a.clearance() == null || other.getClearance() == null
                || same(a.clearance(), other.getClearance()), d);
        differ("lighting", a.optionLighting() == null || other.getOptionLighting() == null
                || a.optionLighting() == other.getOptionLighting(), d);
        List<String> out = new ArrayList<>();
        if (!d.isEmpty()) {
            out.add("It is not the same product as " + other.getSkuId() + ": different " + String.join(", ", d));
        }
        if (blank(a.colourName()) || blank(other.getColourName())) {
            out.add("This SKU and " + other.getSkuId() + " must both have a colour name");
        } else if (a.colourName().trim().equalsIgnoreCase(other.getColourName().trim())) {
            out.add("Colour '" + a.colourName().trim() + "' is already used by " + other.getSkuId());
        }
        return out;
    }

    private static void differ(String label, boolean same, List<String> d) {
        if (!same) {
            d.add(label);
        }
    }

    private static boolean same(BigDecimal a, BigDecimal b) {
        return a == null || b == null ? a == b : a.compareTo(b) == 0;
    }

    private static boolean same(ProductClearance a, ProductClearance b) {
        return a.required() == b.required() && same(a.leftMm(), b.leftMm()) && same(a.rightMm(), b.rightMm())
                && same(a.aboveMm(), b.aboveMm()) && same(a.belowMm(), b.belowMm()) && same(a.frontMm(), b.frontMm());
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
