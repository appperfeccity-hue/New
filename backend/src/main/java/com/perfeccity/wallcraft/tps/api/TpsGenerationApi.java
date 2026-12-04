package com.perfeccity.wallcraft.tps.api;

import java.util.List;
import java.util.Optional;

/** TPS capability operations, invoked only by the Project module. */
public interface TpsGenerationApi {

    String OFFICIAL_TITLE = "TECHNICAL PRODUCTION SPECIFICATION — NOT A COMMERCIAL QUOTATION";

    /** Validates the request technically, assembles and renders the PDF, stores it and returns its reference. */
    TpsDocumentReference generate(TpsGenerationRequest request);

    Optional<TpsDocumentReference> find(String documentId);

    List<TpsDocumentReference> findAll(List<String> documentIds);

    Optional<byte[]> content(String documentId);
}
