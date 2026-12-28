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

    /** The publication the project was created from, also after that design is withdrawn. */
    public Optional<PublishedDesignApi.PublishedDesign> publication(String designId, String publicationReference) {
        return publishedDesigns.getPublication(designId, publicationReference);
    }

    /** True while the publication the project was created from can still be selected for new projects. */
    public boolean stillPublished(String designId, String publicationReference) {
        return publishedDesigns.getPublished(designId)
                .filter(d -> publicationReference.equals(d.reference().publicationReference()))
                .isPresent();
    }

    /** The Reference BOM of the publication the project was created from, also after that design is withdrawn. */
    public Optional<List<ReferenceBomApi.ReferenceBomLineView>> referenceBom(String designId, String publicationReference) {
        return referenceBoms.getReferenceBomOfPublication(designId, publicationReference);
    }
}
