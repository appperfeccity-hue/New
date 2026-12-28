package com.perfeccity.wallcraft.design.api;

import java.time.Instant;

/**
 * Traceable reference to a published Design Template: stable {@code designId} plus the publication reference that
 * a Project retains as {@code sourcePublicationReference} (BR-41, §13.1). No design-version identity exists.
 *
 * @param selectable false for a design published before it had to state its wall purpose, room, lighting, walls and
 *                   Zone limits; a new project cannot start from it
 */
public record DesignReference(String designId, String name, String wallType, String status,
                              String publicationReference, Instant publishedAt, String wallPurpose, String room,
                              String lightingType, boolean selectable) {
}
