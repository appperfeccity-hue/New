package com.perfeccity.wallcraft.design.internal.service;

import com.perfeccity.wallcraft.design.api.DesignReference;
import com.perfeccity.wallcraft.design.api.PublishedDesignApi;
import com.perfeccity.wallcraft.design.api.ReferenceBomApi;
import com.perfeccity.wallcraft.design.internal.layout.Layout;
import com.perfeccity.wallcraft.design.internal.persistence.DesignTemplateRepository;
import com.perfeccity.wallcraft.design.internal.persistence.LayoutRepository;
import com.perfeccity.wallcraft.design.internal.persistence.PlacementRepository;
import com.perfeccity.wallcraft.design.internal.persistence.ReferenceBomLineRepository;
import com.perfeccity.wallcraft.design.internal.persistence.WallItemRepository;
import com.perfeccity.wallcraft.design.internal.persistence.ZoneRepository;
import com.perfeccity.wallcraft.design.internal.placement.Placement;
import com.perfeccity.wallcraft.design.internal.template.DesignStatus;
import com.perfeccity.wallcraft.design.internal.template.DesignTemplate;
import com.perfeccity.wallcraft.design.internal.wallitem.WallItem;
import com.perfeccity.wallcraft.design.internal.zone.Zone;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Read side of Design Truth. Implements the published Design API (Consultant consumption) and the Designer
 * workspace read models. Returns immutable DTOs only (TR-51, TR-52).
 */
@Service
@Transactional(readOnly = true)
public class DesignQueryService implements PublishedDesignApi, ReferenceBomApi {

    private final DesignTemplateRepository designs;
    private final LayoutRepository layouts;
    private final ZoneRepository zones;
    private final PlacementRepository placements;
    private final ReferenceBomLineRepository bomLines;
    private final WallItemRepository wallItems;
    private final DesignService designService;

    public DesignQueryService(DesignTemplateRepository designs, LayoutRepository layouts, ZoneRepository zones,
                              PlacementRepository placements, ReferenceBomLineRepository bomLines,
                              WallItemRepository wallItems, DesignService designService) {
        this.designs = designs;
        this.layouts = layouts;
        this.zones = zones;
        this.placements = placements;
        this.bomLines = bomLines;
        this.wallItems = wallItems;
        this.designService = designService;
    }

    // ------------------------------------------------------------------ published Design API

    @Override
    public List<DesignReference> listPublished() {
        return designs.findByStatusOrderByPublishedAtDesc(DesignStatus.PUBLISHED).stream().map(this::reference).toList();
    }

    @Override
    public Optional<PublishedDesign> getPublished(String designId) {
        return designs.findById(designId)
                .filter(d -> d.getStatus() == DesignStatus.PUBLISHED)
                .map(this::view);
    }

    @Override
    public Optional<PublishedDesign> getPublication(String designId, String publicationReference) {
        return designs.findById(designId)
                .filter(d -> d.getStatus() != DesignStatus.DRAFT && d.isPublicationContentVerified())
                .filter(d -> d.getPublicationReference().equals(publicationReference))
                .map(this::view);
    }

    private PublishedDesign view(DesignTemplate d) {
        Structure s = structure(d.getDesignId());
        List<LayoutView> views = s.layouts().stream().map(l -> new LayoutView(l.getLayoutId(), l.getLabel(),
                l.getWidthMm(), l.getHeightMm(), wall(l), s.zonesOf(l).stream().map(z -> new ZoneView(z.getZoneId(),
                        z.getLabel(), z.getFaceIndex(), z.getAreaMm2(),
                        z.getPolygon().stream().map(p -> new double[]{p.get(0), p.get(1)}).toList(),
                        limits(z), s.placementsOf(z).stream().map(p -> new PlacementView(p.getPlacementId(),
                                p.getSkuId(), p.getClassification(), p.getXMm(), p.getYMm(), p.getNotes(),
                                List.copyOf(p.getOfferedColours())))
                                .toList())).toList(),
                s.itemsOf(l).stream().map(i -> new WallItemView(i.getWallItemId(), i.getSkuId(), i.getXMm(),
                        i.getYMm(), i.isRequired(), i.getNotes())).toList())).toList();
        return new PublishedDesign(reference(d), d.getDescription(), views);
    }

    @Override
    public List<ReferenceBomLineView> getReferenceBom(String designId) {
        return designs.findById(designId)
                .filter(d -> d.getStatus() == DesignStatus.PUBLISHED)
                .map(d -> referenceBomLines(designId))
                .orElse(List.of());
    }

    @Override
    public Optional<List<ReferenceBomLineView>> getReferenceBomOfPublication(String designId, String publicationReference) {
        return designs.findById(designId)
                .filter(d -> d.getStatus() != DesignStatus.DRAFT && d.isPublicationContentVerified())
                .filter(d -> d.getPublicationReference().equals(publicationReference))
                .map(d -> referenceBomLines(designId));
    }

    private List<ReferenceBomLineView> referenceBomLines(String designId) {
        return bomLines.findByDesignIdOrderByLineNo(designId).stream()
                .map(l -> new ReferenceBomLineView(l.getLineNo(), l.getLayoutId(), l.getZoneId(), l.getSkuId(),
                        l.getClassification(), l.getQuantity(), l.getUnit(), l.getPrimaryAnchorLineNo(), l.getNotes()))
                .toList();
    }

    // ------------------------------------------------------------------ Designer workspace

    public List<DesignViews.DesignSummary> listAll() {
        return designs.findAllByOrderByUpdatedAtDesc().stream().map(d -> {
            List<Layout> ls = layouts.findByDesignIdOrderByPosition(d.getDesignId());
            int zoneCount = zones.findByLayoutIdInOrderByLayoutIdAscFaceIndexAsc(
                    ls.stream().map(Layout::getLayoutId).toList()).size();
            return new DesignViews.DesignSummary(d.getDesignId(), d.getName(), d.getWallType().name(),
                    d.getStatus().name(), d.getPublicationReference(), d.getPublishedAt(), d.getUpdatedAt(), ls.size(),
                    zoneCount);
        }).toList();
    }

    public DesignViews.DesignDetail detail(String designId) {
        DesignTemplate d = designService.get(designId);
        Structure s = structure(designId);
        List<DesignViews.LayoutDetail> layoutDetails = s.layouts().stream().map(l -> new DesignViews.LayoutDetail(
                l.getLayoutId(), l.getLabel(), l.getWidthMm(), l.getHeightMm(), l.getGeometryStatus(),
                l.getDxfFileName(), l.getGeometryInput(), l.getGeometryStats(), l.getGeometryWarnings(),
                l.getGeometryProcessedAt(), wall(l),
                s.zonesOf(l).stream().map(z -> new DesignViews.ZoneDetail(z.getZoneId(), z.getLabel(), z.getFaceIndex(),
                        z.getAreaMm2(), z.getCentroidX(), z.getCentroidY(), z.getPolygon(), z.getAdjacentFaces(),
                        z.rectangular(), z.drawnWidthMm(), z.drawnHeightMm(), limits(z),
                        s.placementsOf(z).stream().map(DesignQueryService::placement).toList())).toList(),
                s.itemsOf(l).stream().map(i -> new DesignViews.WallItemDetail(i.getWallItemId(), i.getSkuId(), i.getXMm(),
                        i.getYMm(), i.isRequired(), i.isClearOfFittings(), i.getNotes())).toList())).toList();
        List<DesignViews.BomLine> lines = bomLines.findByDesignIdOrderByLineNo(designId).stream()
                .map(l -> new DesignViews.BomLine(l.getLineNo(), l.getLayoutId(), l.getZoneId(), l.getSkuId(),
                        l.getClassification(), l.getQuantity(), l.getUnit(), l.getPrimaryAnchorLineNo(), l.getNotes()))
                .toList();
        List<String> blockers = d.getStatus() == DesignStatus.PUBLISHED ? List.of() : designService.publicationBlockers(d);
        return new DesignViews.DesignDetail(d.getDesignId(), d.getName(), d.getDescription(), d.getWallType().name(),
                d.getStatus().name(), d.getPublicationReference(), d.getPublicationCount(), d.getPublishedAt(),
                d.getUpdatedAt(), name(d.getWallPurpose()), name(d.getRoom()), name(d.getLightingType()), layoutDetails, lines, blockers);
    }

    static DesignViews.PlacementDetail placement(Placement p) {
        return new DesignViews.PlacementDetail(p.getPlacementId(), p.getZoneId(), p.getSkuId(), p.getClassification(),
                p.getXMm(), p.getYMm(), p.getNotes(), List.copyOf(p.getOfferedColours()));
    }

    private DesignReference reference(DesignTemplate d) {
        return new DesignReference(d.getDesignId(), d.getName(), d.getWallType().name(), d.getStatus().name(),
                d.getPublicationReference(), d.getPublishedAt(), name(d.getWallPurpose()), name(d.getRoom()),
                name(d.getLightingType()), d.statesItsFacts());
    }

    private static String name(Enum<?> e) {
        return e == null ? null : e.name();
    }

    private static WallView wall(Layout l) {
        return l.onWall() ? new WallView(l.getWallWidthMm(), l.getWallHeightMm(), l.getWallXMm(), l.getWallYMm()) : null;
    }

    private static ZoneLimits limits(Zone z) {
        return z.limited() ? new ZoneLimits(z.getMinWidthMm(), z.getMaxWidthMm(), z.getMinHeightMm(), z.getMaxHeightMm())
                : null;
    }

    private record Structure(List<Layout> layouts, Map<Long, List<Zone>> zones, Map<Long, List<Placement>> placements,
                             Map<Long, List<WallItem>> wallItems) {
        List<WallItem> itemsOf(Layout l) {
            return wallItems.getOrDefault(l.getLayoutId(), List.of());
        }

        List<Zone> zonesOf(Layout l) {
            return zones.getOrDefault(l.getLayoutId(), List.of());
        }

        List<Placement> placementsOf(Zone z) {
            return placements.getOrDefault(z.getZoneId(), List.of());
        }
    }

    private Structure structure(String designId) {
        List<Layout> ls = layouts.findByDesignIdOrderByPosition(designId);
        List<Zone> zs = zones.findByLayoutIdInOrderByLayoutIdAscFaceIndexAsc(ls.stream().map(Layout::getLayoutId).toList());
        List<Placement> ps = placements.findByZoneIdInOrderByPlacementId(zs.stream().map(Zone::getZoneId).toList());
        return new Structure(ls, zs.stream().collect(Collectors.groupingBy(Zone::getLayoutId)),
                ps.stream().collect(Collectors.groupingBy(Placement::getZoneId)),
                wallItems.findByLayoutIdInOrderByWallItemId(ls.stream().map(Layout::getLayoutId).toList()).stream()
                        .collect(Collectors.groupingBy(WallItem::getLayoutId)));
    }
}
