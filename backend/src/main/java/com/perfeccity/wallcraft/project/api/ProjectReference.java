package com.perfeccity.wallcraft.project.api;

/** Project configuration identity with its source traceability (§13.1). */
public record ProjectReference(String configurationDesignId, String name, String sourceDesignId,
                               String sourcePublicationReference, String actualBomState) {
}
