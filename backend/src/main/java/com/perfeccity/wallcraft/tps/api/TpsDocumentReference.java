package com.perfeccity.wallcraft.tps.api;

import java.time.Instant;

/**
 * Technical artifact metadata of a generated TPS, returned to the Project module (S2 §8.4 step 9). It carries no
 * project identity or protection reference: the Project-to-TPS association is owned by Project only (DR-16, DR-21).
 */
public record TpsDocumentReference(String documentId, String title, long sizeBytes, String sha256,
                                   Instant generatedAt) {
}
