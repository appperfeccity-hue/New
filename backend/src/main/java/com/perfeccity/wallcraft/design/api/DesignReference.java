package com.perfeccity.wallcraft.design.api;

import java.time.Instant;

/**
 * Traceable reference to a published Design Template: stable {@code designId} plus the publication reference that
 * a Project retains as {@code sourcePublicationReference} (BR-41, §13.1). No design-version identity exists.
 */
public record DesignReference(String designId, String name, String wallType, String status,
                              String publicationReference, Instant publishedAt) {
}
