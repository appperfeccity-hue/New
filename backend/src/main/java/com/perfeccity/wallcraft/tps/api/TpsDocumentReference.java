package com.perfeccity.wallcraft.tps.api;

import java.time.Instant;

/** Technical artifact metadata of a generated TPS, returned to the Project module (S2 §8.4 step 9). */
public record TpsDocumentReference(String documentId, String title, String configurationDesignId,
                                   String protectionReference, long sizeBytes, String sha256, Instant generatedAt) {
}
