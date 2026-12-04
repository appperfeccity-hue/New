package com.perfeccity.wallcraft.design.internal.library;

import com.perfeccity.wallcraft.design.api.DesignReference;
import com.perfeccity.wallcraft.design.api.PublishedDesignApi;
import com.perfeccity.wallcraft.design.api.ReferenceBomApi;
import com.perfeccity.wallcraft.design.internal.service.DesignProblem;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Design Library — published designs for discovery and selection (Designer and Consultant). Read-only: published
 * Design Truth is never modified through this interface.
 */
@RestController
@RequestMapping("/api/design/library/published")
class DesignLibraryController {

    private final PublishedDesignApi publishedDesigns;
    private final ReferenceBomApi referenceBoms;

    DesignLibraryController(PublishedDesignApi publishedDesigns, ReferenceBomApi referenceBoms) {
        this.publishedDesigns = publishedDesigns;
        this.referenceBoms = referenceBoms;
    }

    record PublishedDesignDetail(PublishedDesignApi.PublishedDesign design,
                                 List<ReferenceBomApi.ReferenceBomLineView> referenceBom) {
    }

    @GetMapping
    List<DesignReference> list() {
        return publishedDesigns.listPublished();
    }

    @GetMapping("/{designId}")
    PublishedDesignDetail get(@PathVariable String designId) {
        return publishedDesigns.getPublished(designId)
                .map(d -> new PublishedDesignDetail(d, referenceBoms.getReferenceBom(designId)))
                .orElseThrow(() -> DesignProblem.notFound("Published design " + designId));
    }
}
