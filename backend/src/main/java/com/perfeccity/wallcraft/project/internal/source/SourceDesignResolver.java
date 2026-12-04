package com.perfeccity.wallcraft.project.internal.source;

import com.perfeccity.wallcraft.design.api.PublishedDesignApi;
import com.perfeccity.wallcraft.design.api.ReferenceBomApi;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** Consumes published Design Templates through {@code design :: api} only (S2 §11.1). */
@Component
public class SourceDesignResolver {

    private final PublishedDesignApi publishedDesigns;
    private final ReferenceBomApi referenceBoms;

    public SourceDesignResolver(PublishedDesignApi publishedDesigns, ReferenceBomApi referenceBoms) {
        this.publishedDesigns = publishedDesigns;
        this.referenceBoms = referenceBoms;
    }

    public Optional<PublishedDesignApi.PublishedDesign> published(String designId) {
        return publishedDesigns.getPublished(designId);
    }

    /** The Reference BOM of the same publication the project was created from, if it is still published. */
    public Optional<List<ReferenceBomApi.ReferenceBomLineView>> referenceBom(String designId, String publicationReference) {
        return publishedDesigns.getPublished(designId)
                .filter(d -> publicationReference.equals(d.reference().publicationReference()))
                .map(d -> referenceBoms.getReferenceBom(designId));
    }
}
