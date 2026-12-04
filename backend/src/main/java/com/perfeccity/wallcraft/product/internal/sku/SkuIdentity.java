package com.perfeccity.wallcraft.product.internal.sku;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * SKU identity-generation contract (BR-88): {@code skuId = [PRODUCTFAMILY]-[CATEGORY]-[PROFILE]-[VARIANT]}.
 * There is no separate SKU Code (BR-89) and no skuVersion (BR-85).
 */
public final class SkuIdentity {

    private static final Pattern CODE = Pattern.compile("[A-Z0-9]{1,12}");

    private SkuIdentity() {
    }

    public static String normalizeCode(String code) {
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }

    public static boolean isValidCode(String code) {
        return code != null && CODE.matcher(code).matches();
    }

    public static String generate(String family, String category, String profile, String variant) {
        return String.join("-", normalizeCode(family), normalizeCode(category), normalizeCode(profile),
                normalizeCode(variant));
    }
}
