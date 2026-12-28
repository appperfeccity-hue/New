package com.perfeccity.wallcraft.project.internal.service;

import com.perfeccity.wallcraft.project.api.ProjectQueryApi;
import com.perfeccity.wallcraft.project.api.ProjectReference;
import com.perfeccity.wallcraft.project.internal.configuration.ProjectConfiguration;
import com.perfeccity.wallcraft.project.internal.lifecycle.ActualBomState;
import com.perfeccity.wallcraft.project.internal.persistence.ActualBomLineRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectConfigurationRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectLayoutRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectPlacementRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectTpsDocumentRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectColourRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectWallItemRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectZoneRepository;
import com.perfeccity.wallcraft.project.internal.persistence.SiteAdaptationRepository;
import com.perfeccity.wallcraft.design.api.ConfigurationCheckApi;
import com.perfeccity.wallcraft.design.api.PublishedDesignApi;
import com.perfeccity.wallcraft.project.internal.check.ProjectCheck;
import com.perfeccity.wallcraft.project.internal.placement.ProjectColour;
import com.perfeccity.wallcraft.project.internal.placement.ProjectPlacement;
import com.perfeccity.wallcraft.project.internal.placement.ProjectWallItem;
import com.perfeccity.wallcraft.project.internal.source.ProjectZone;
import com.perfeccity.wallcraft.project.internal.source.SourceDesignResolver;
import com.perfeccity.wallcraft.project.internal.tpsassociation.ProjectTpsDocument;
import com.perfeccity.wallcraft.tps.api.TpsDocumentReference;
import com.perfeccity.wallcraft.tps.api.TpsGenerationApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProjectQueryService implements ProjectQueryApi {

    private final ProjectConfigurationRepository projects;
    private final ProjectLayoutRepository layouts;
    private final ProjectZoneRepository zones;
    private final ProjectPlacementRepository placements;
    private final ProjectWallItemRepository wallItems;
    private final ProjectColourRepository colours;
    private final ProjectCheck check;
    private final SiteAdaptationRepository adaptations;
    private final ActualBomLineRepository bomLines;
    private final ProjectTpsDocumentRepository tpsDocuments;
    private final SourceDesignResolver sourceDesigns;
    private final TpsGenerationApi tps;

    public ProjectQueryService(ProjectConfigurationRepository projects, ProjectLayoutRepository layouts,
                               ProjectZoneRepository zones, ProjectPlacementRepository placements,
                          ProjectWallItemRepository wallItems, ProjectColourRepository colours, ProjectCheck check,
                               SiteAdaptationRepository adaptations, ActualBomLineRepository bomLines,
                               ProjectTpsDocumentRepository tpsDocuments, SourceDesignResolver sourceDesigns,
                               TpsGenerationApi tps) {
        this.projects = projects;
        this.layouts = layouts;
        this.zones = zones;
        this.placements = placements;
        this.wallItems = wallItems;
        this.colours = colours;
        this.check = check;
        this.adaptations = adaptations;
        this.bomLines = bomLines;
        this.tpsDocuments = tpsDocuments;
        this.sourceDesigns = sourceDesigns;
        this.tps = tps;
    }

    @Override
    public List<ProjectReference> listProjects() {
        return accessibleProjects().stream().map(ProjectQueryService::reference).toList();
    }

    @Override
    public Optional<ProjectReference> getProject(String configurationDesignId) {
        return projects.findById(configurationDesignId).filter(ProjectAccess::accessible)
                .map(ProjectQueryService::reference);
    }

    public List<ProjectViews.ProjectSummary> listSummaries() {
        return accessibleProjects().stream()
                .map(p -> new ProjectViews.ProjectSummary(p.getConfigurationDesignId(), p.getName(), p.getSiteName(),
                        p.getSourceDesignId(), p.getSourceDesignName(), p.getSourcePublicationReference(),
                        p.getActualBomState().name(), p.getUpdatedAt()))
                .toList();
    }

    public ProjectViews.ProjectDetail detail(String id) {
        ProjectConfiguration p = projects.findById(id).filter(ProjectAccess::accessible)
                .orElseThrow(() -> ProjectProblem.notFound("Project " + id));
        return detail(p);
    }

    public ProjectViews.ProjectDetail detail(ProjectConfiguration p) {
        String id = p.getConfigurationDesignId();
        List<ProjectZone> allZones = zones.findByConfigurationDesignIdOrderBySourceLayoutIdAscLabelAsc(id);
        List<ProjectWallItem> allItems = wallItems.findByConfigurationDesignIdOrderById(id);
        List<ProjectPlacement> allPlacements = placements.findByConfigurationDesignIdOrderById(id);
        // Limits, offered colours and the published wall are Design Truth: read, never stored here.
        Map<Long, PublishedDesignApi.WallView> drawnWalls = new HashMap<>();
        Map<Long, PublishedDesignApi.ZoneLimits> limits = new HashMap<>();
        Map<Long, List<String>> offered = new HashMap<>();
        sourceDesigns.publication(p.getSourceDesignId(), p.getSourcePublicationReference())
                .ifPresent(d -> d.layouts().forEach(l -> {
                    drawnWalls.put(l.layoutId(), l.wall());
                    l.zones().forEach(z -> {
                        limits.put(z.zoneId(), z.limits());
                        z.placements().forEach(x -> offered.put(x.placementId(), x.offeredColours()));
                    });
                }));
        Map<Long, String> chosen = colours.findByConfigurationDesignId(id).stream()
                .collect(Collectors.toMap(ProjectColour::getProjectPlacementId, ProjectColour::getSkuId));
        List<ConfigurationCheckApi.Finding> findings = p.getActualBomState() == ActualBomState.PREPARED
                || p.getActualBomState() == ActualBomState.VALIDATED ? check.check(p) : null;
        List<ProjectViews.LayoutDetail> layoutViews = layouts.findByConfigurationDesignIdOrderByLabel(id).stream()
                .map(l -> new ProjectViews.LayoutDetail(l.getSourceLayoutId(), l.getLabel(), l.getDesignWidthMm(),
                        l.getDesignHeightMm(), l.getActualWidthMm(), l.getActualHeightMm(),
                        l.getWallWidthMm(), l.getWallHeightMm(), drawnWalls.get(l.getSourceLayoutId()),
                        allZones.stream().filter(z -> z.getSourceLayoutId().equals(l.getSourceLayoutId()))
                                .map(z -> new ProjectViews.ZoneDetail(z.getSourceZoneId(), z.getLabel(), z.getAreaMm2(),
                                        z.getPolygon(), z.getWidthMm(), z.getHeightMm(), limits.get(z.getSourceZoneId()),
                                        allPlacements.stream()
                                        .filter(pl -> pl.getSourceZoneId().equals(z.getSourceZoneId()))
                                        .map(pl -> new ProjectViews.PlacementDetail(pl.getId(), pl.getSourceZoneId(),
                                                pl.getDesignSkuId(), pl.getSkuId(), pl.getClassification(),
                                                pl.getXMm(), pl.getYMm(), pl.getNotes(), chosen.get(pl.getId()),
                                                offered.getOrDefault(pl.getSourcePlacementId(), List.of())))
                                        .toList()))
                                .toList(),
                        allItems.stream().filter(i -> i.getSourceLayoutId().equals(l.getSourceLayoutId()))
                                .map(i -> new ProjectViews.WallItemDetail(i.getId(), i.getSkuId(), i.getXMm(), i.getYMm(),
                                        i.isRequired(), i.isIncluded(), i.getNotes()))
                                .toList()))
                .toList();
        List<ProjectViews.AdaptationDetail> adaptationViews = adaptations.findByConfigurationDesignIdOrderById(id)
                .stream().map(a -> new ProjectViews.AdaptationDetail(a.getId(), a.getSourceLayoutId(),
                        a.getCategory().name(), a.getDescription(), a.getCreatedAt()))
                .toList();
        List<ProjectViews.BomLine> bom = bomLines.findByConfigurationDesignIdOrderByLineNo(id).stream()
                .map(l -> new ProjectViews.BomLine(l.getLineNo(), l.getSourceLayoutId(), l.getSourceZoneId(),
                        l.getSkuId(), l.getClassification(), l.getQuantity(), l.getUnit(), l.getPrimaryAnchorLineNo(),
                        l.getNotes()))
                .toList();
        List<ProjectTpsDocument> associations = tpsDocuments.findByConfigurationDesignIdOrderByRequestedAtDesc(id);
        Map<String, TpsDocumentReference> refs = tps.findAll(associations.stream()
                        .map(ProjectTpsDocument::getTpsDocumentId).toList()).stream()
                .collect(Collectors.toMap(TpsDocumentReference::documentId, Function.identity()));
        List<ProjectViews.TpsDetail> tpsViews = associations.stream().map(a -> {
            TpsDocumentReference r = refs.get(a.getTpsDocumentId());
            return new ProjectViews.TpsDetail(a.getTpsDocumentId(), r == null ? null : r.title(),
                    a.getProtectionReference(), r == null ? 0 : r.sizeBytes(), r == null ? null : r.sha256(),
                    r == null ? a.getRequestedAt() : r.generatedAt(), a.getRequestedBy());
        }).toList();
        boolean stillPublished = sourceDesigns
                .stillPublished(p.getSourceDesignId(), p.getSourcePublicationReference());
        boolean referenceBomAvailable = sourceDesigns
                .referenceBom(p.getSourceDesignId(), p.getSourcePublicationReference()).isPresent();
        return new ProjectViews.ProjectDetail(id, p.getName(), p.getSiteName(), p.getSiteAddress(),
                p.getSourceDesignId(), p.getSourceDesignName(), p.getSourcePublicationReference(), stillPublished,
                referenceBomAvailable, p.getActualBomState().name(), p.getCreatedBy(), p.getCreatedAt(), p.getUpdatedAt(),
                p.getValidatedAt(), p.getApprovedBy(), p.getApprovedAt(), p.getApprovalReference(), p.getProtectedBy(),
                p.getProtectedAt(), p.getAcceptanceAndPaymentConfirmed(),
                p.getProtectionReference(), p.getWallPurpose(), p.getWallType(), p.isFurnitureChecked(), findings,
                layoutViews, adaptationViews, bom, tpsViews, allowedActions(p.getActualBomState()));
    }

    static List<String> allowedActions(ActualBomState s) {
        return switch (s) {
            case PREPARED -> List.of("EDIT", "VALIDATE");
            case VALIDATED -> List.of("APPROVE", "REOPEN");
            case APPROVED -> List.of("PROTECT", "REOPEN");
            case PROTECTED -> List.of("GENERATE_TPS");
        };
    }

    public Optional<byte[]> tpsContent(String id, String documentId) {
        if (projects.findById(id).filter(ProjectAccess::accessible).isEmpty()) {
            return Optional.empty();
        }
        boolean associated = tpsDocuments.findByConfigurationDesignIdOrderByRequestedAtDesc(id).stream()
                .anyMatch(a -> a.getTpsDocumentId().equals(documentId));
        return associated ? tps.content(documentId) : Optional.empty();
    }

    /** Only the current user's own projects (N-01, C-09 option S-A). */
    private List<ProjectConfiguration> accessibleProjects() {
        String user = ProjectAccess.currentUser();
        return user == null ? List.of() : projects.findByCreatedByOrderByUpdatedAtDesc(user);
    }

    private static ProjectReference reference(ProjectConfiguration p) {
        return new ProjectReference(p.getConfigurationDesignId(), p.getName(), p.getSourceDesignId(),
                p.getSourcePublicationReference(), p.getActualBomState().name());
    }
}
