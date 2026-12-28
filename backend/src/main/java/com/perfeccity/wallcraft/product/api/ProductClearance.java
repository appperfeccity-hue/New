package com.perfeccity.wallcraft.product.api;

import java.math.BigDecimal;

/**
 * Recorded clearance statement of a SKU. A missing statement ({@code null}) means "not recorded" and is never a pass.
 *
 * @param required false when Admin recorded that no clearance is needed; then every side is null
 */
public record ProductClearance(boolean required, BigDecimal leftMm, BigDecimal rightMm, BigDecimal aboveMm,
                               BigDecimal belowMm, BigDecimal frontMm) {
}
