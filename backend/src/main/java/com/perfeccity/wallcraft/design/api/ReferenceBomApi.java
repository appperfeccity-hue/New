package com.perfeccity.wallcraft.design.api;

import java.math.BigDecimal;
import java.util.List;

/** Read-only access to the Designer-owned Reference BOM of a published design (§5.4). */
public interface ReferenceBomApi {

    /** Lines of the published design's Reference BOM; empty when the design is not published. */
    List<ReferenceBomLineView> getReferenceBom(String designId);

    record ReferenceBomLineView(int lineNo, Long layoutId, Long zoneId, String skuId, String classification,
                                BigDecimal quantity, String unit, Integer primaryAnchorLineNo, String notes) {
    }
}
