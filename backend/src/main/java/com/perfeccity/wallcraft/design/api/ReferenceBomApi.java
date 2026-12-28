package com.perfeccity.wallcraft.design.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Read-only access to the Designer-owned Reference BOM of a published design (§5.4). */
public interface ReferenceBomApi {

    /** Lines of the published design's Reference BOM; empty when the design is not published. */
    List<ReferenceBomLineView> getReferenceBom(String designId);

    /**
     * Lines of one exact publication, also after the design has been withdrawn, so that a project created from it can
     * keep reading them. Empty when the reference is not that of the design's retained content.
     */
    Optional<List<ReferenceBomLineView>> getReferenceBomOfPublication(String designId, String publicationReference);

    record ReferenceBomLineView(int lineNo, Long layoutId, Long zoneId, String skuId, String classification,
                                BigDecimal quantity, String unit, Integer primaryAnchorLineNo, String notes) {
    }
}
