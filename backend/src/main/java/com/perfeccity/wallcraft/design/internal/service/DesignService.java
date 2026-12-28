package com.perfeccity.wallcraft.design.internal.service;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryEngine;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryRejectedException;
import com.perfeccity.wallcraft.design.internal.geometry.ValidatedGeometry;
import com.perfeccity.wallcraft.design.internal.geometry.dxf.DxfDocument;
import com.perfeccity.wallcraft.design.internal.geometry.dxf.DxfParser;
import com.perfeccity.wallcraft.design.internal.layout.Layout;
import com.perfeccity.wallcraft.design.internal.persistence.DesignTemplateRepository;
import com.perfeccity.wallcraft.design.internal.persistence.LayoutRepository;
import com.perfeccity.wallcraft.design.internal.persistence.PlacementRepository;
import com.perfeccity.wallcraft.design.internal.persistence.ReferenceBomLineRepository;
import com.perfeccity.wallcraft.design.internal.persistence.WallItemRepository;
import com.perfeccity.wallcraft.design.internal.persistence.ZoneRepository;
import com.perfeccity.wallcraft.design.internal.placement.Placement;
import com.perfeccity.wallcraft.design.internal.placement.PlacementRules;
import com.perfeccity.wallcraft.design.internal.publication.DesignFactsPolicy;
import com.perfeccity.wallcraft.design.internal.publication.PublicationPolicy;
import com.perfeccity.wallcraft.design.internal.referencebom.ReferenceBomLine;
import com.perfeccity.wallcraft.design.internal.referencebom.ReferenceBomValidation;
import com.perfeccity.wallcraft.design.internal.skuassociation.SkuAssociationValidator;
import com.perfeccity.wallcraft.design.internal.template.DesignStatus;
import com.perfeccity.wallcraft.design.internal.template.DesignTemplate;
import com.perfeccity.wallcraft.design.internal.template.LightingType;
import com.perfeccity.wallcraft.design.internal.template.WallType;
import com.perfeccity.wallcraft.design.internal.wallitem.WallItem;
import com.perfeccity.wallcraft.design.internal.wallitem.WallItemRules;
import com.perfeccity.wallcraft.design.internal.zone.Zone;
import com.perfeccity.wallcraft.design.internal.zone.ZoneAssociation;
import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi;
import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi.StorageOwner;
import com.perfeccity.wallcraft.product.api.OptionLighting;
import com.perfeccity.wallcraft.product.api.ProductRole;
import com.perfeccity.wallcraft.product.api.ProductRoleLockApi;
import com.perfeccity.wallcraft.product.api.ProductSpecification;
import jakarta.persistence.EntityManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Design Truth business rules (Designer authority). */
@Service
@Transactional
public class DesignService {

    private static final String PRIMARY = "PRIMARY";
    private static final String OPTION = "OPTION";
    private static final String ADD_ON = "ADD_ON";
    private static final int NAME_MAX = 200;
    private static final String COPY_SUFFIX = " (copy)";
    private static final BigDecimal DEFAULT_WIDTH = BigDecimal.valueOf(4000);
    private static final BigDecimal DEFAULT_HEIGHT = BigDecimal.valueOf(2800);

    private final DesignTemplateRepository designs;
    private final LayoutRepository layouts;
    private final ZoneRepository zones;
    private final PlacementRepository placements;
    private final ReferenceBomLineRepository bomLines;
    private final WallItemRepository wallItems;
    private final GeometryEngine engine;
    private final DxfParser dxfParser;
    private final ObjectStorageApi storage;
    private final SkuAssociationValidator skuValidator;
    private final ReferenceBomValidation bomValidation;
    private final ProductRoleLockApi roleLocks;
    private final EntityManager em;

    public DesignService(DesignTemplateRepository designs, LayoutRepository layouts, ZoneRepository zones,
                         PlacementRepository placements, ReferenceBomLineRepository bomLines,
                         WallItemRepository wallItems, GeometryEngine engine,
                         DxfParser dxfParser, ObjectStorageApi storage, SkuAssociationValidator skuValidator,
                         ReferenceBomValidation bomValidation, ProductRoleLockApi roleLocks, EntityManager em) {
        this.designs = designs;
        this.layouts = layouts;
        this.zones = zones;
        this.placements = placements;
        this.bomLines = bomLines;
        this.wallItems = wallItems;
        this.engine = engine;
        this.dxfParser = dxfParser;
        this.storage = storage;
        this.skuValidator = skuValidator;
        this.bomValidation = bomValidation;
        this.roleLocks = roleLocks;
        this.em = em;
    }

    // ------------------------------------------------------------------ template

    public DesignTemplate create(DesignCommands.CreateDesign c) {
        if (c.name() == null || c.name().isBlank()) {
            throw DesignProblem.rejected("DESIGN_INVALID", "Design name is required", List.of());
        }
        WallType wallType = c.wallType() == null ? WallType.STRAIGHT : c.wallType();
        String designId = String.format("DSN-%05d", designs.nextDesignNumber());
        DesignTemplate design = designs.save(new DesignTemplate(designId, c.name().trim(), c.description(), wallType,
                currentUser()));
        for (int i = 0; i < wallType.layouts(); i++) {
            layouts.save(new Layout(designId, String.valueOf((char) ('A' + i)), i, DEFAULT_WIDTH, DEFAULT_HEIGHT));
        }
        return design;
    }

    public DesignTemplate update(String designId, DesignCommands.UpdateDesign c) {
        DesignTemplate design = editable(designId);
        if (c.name() == null || c.name().isBlank()) {
            throw DesignProblem.rejected("DESIGN_INVALID", "Design name is required", List.of());
        }
        design.rename(c.name().trim(), c.description());
        return design;
    }

    /**
     * Copy as new design (build plan step 1, P1): the way to change a design that has been published. The copy is a
     * draft with its own designId and publication history; the source is only read. The source row is locked so its
     * status cannot change while it is being copied.
     */
    public DesignTemplate copy(String designId, DesignCommands.CopyDesign c) {
        DesignTemplate source = getForUpdate(designId);
        if (source.getStatus() == DesignStatus.DRAFT) {
            throw DesignProblem.conflict("NOT_PUBLISHED",
                    "Only a published or withdrawn design is copied; a draft can be edited directly");
        }
        String name = c.name() == null || c.name().isBlank() ? copyName(source.getName()) : c.name().trim();
        if (name.length() > NAME_MAX) {
            throw DesignProblem.rejected("DESIGN_INVALID", "Design name is limited to " + NAME_MAX + " characters",
                    List.of());
        }
        String newId = String.format("DSN-%05d", designs.nextDesignNumber());
        DesignTemplate copy = designs.save(new DesignTemplate(newId, name, source.getDescription(),
                source.getWallType(), currentUser()));
        copy.describe(source.getWallPurpose(), source.getRoom(), source.getLightingType());

        Map<Long, Long> layoutIds = new HashMap<>();
        for (Layout l : layouts.findByDesignIdOrderByPosition(designId)) {
            Layout created = layouts.save(l.copyFor(newId));
            layoutIds.put(l.getLayoutId(), created.getLayoutId());
            if (l.getDxfStorageKey() != null) {
                byte[] dxf = storage.get(StorageOwner.DESIGN, l.getDxfStorageKey())
                        .orElseThrow(() -> DesignProblem.notFound("Stored DXF"));
                String key = dxfKey(newId, created.getLayoutId());
                storage.put(StorageOwner.DESIGN, key, dxf, "application/dxf");
                created.attachDxf(key, l.getDxfFileName());
            }
        }
        Map<Long, Long> zoneIds = new HashMap<>();
        for (Zone z : zones.findByLayoutIdInOrderByLayoutIdAscFaceIndexAsc(layoutIds.keySet())) {
            zoneIds.put(z.getZoneId(), zones.save(z.copyFor(layoutIds.get(z.getLayoutId()))).getZoneId());
        }
        for (Placement p : placements.findByZoneIdInOrderByPlacementId(zoneIds.keySet())) {
            Placement created = new Placement(zoneIds.get(p.getZoneId()), p.getSkuId(), p.getClassification(),
                    p.getXMm(), p.getYMm(), p.getNotes());
            created.offerColours(p.getOfferedColours());
            placements.save(created);
        }
        for (WallItem i : wallItems.findByLayoutIdInOrderByWallItemId(layoutIds.keySet())) {
            wallItems.save(i.copyFor(layoutIds.get(i.getLayoutId())));
        }
        for (ReferenceBomLine l : bomLines.findByDesignIdOrderByLineNo(designId)) {
            bomLines.save(new ReferenceBomLine(newId, l.getLineNo(),
                    l.getLayoutId() == null ? null : layoutIds.get(l.getLayoutId()),
                    l.getZoneId() == null ? null : zoneIds.get(l.getZoneId()), l.getSkuId(), l.getClassification(),
                    l.getQuantity(), l.getUnit(), l.getPrimaryAnchorLineNo(), l.getNotes()));
        }
        return copy;
    }

    private static String copyName(String name) {
        int keep = Math.min(name.length(), NAME_MAX - COPY_SUFFIX.length());
        return name.substring(0, keep) + COPY_SUFFIX;
    }

    private static String dxfKey(String designId, Long layoutId) {
        return "designs/" + designId + "/layouts/" + layoutId + "/source.dxf";
    }

    public void delete(String designId) {
        DesignTemplate design = getForUpdate(designId);
        if (design.getPublicationCount() > 0) {
            // Projects may trace to a publication of this design (sourcePublicationReference must stay resolvable).
            throw DesignProblem.conflict("DESIGN_WAS_PUBLISHED",
                    "A design that has been published cannot be deleted; withdraw it instead");
        }
        designs.delete(design);
    }

    // ------------------------------------------------------------------ facts of the published design (step 3A)

    public DesignTemplate describe(String designId, DesignCommands.DescribeDesign c) {
        DesignTemplate design = editable(designId);
        if (design.getLightingType() != c.lightingType()) {
            recheckWallItems(design);
        }
        design.describe(c.wallPurpose(), c.room(), c.lightingType());
        return design;
    }

    public Layout placeOnWall(String designId, long layoutId, DesignCommands.PlaceOnWall c) {
        DesignTemplate design = editable(designId);
        Layout layout = layout(design, layoutId);
        List<String> v = DesignFactsPolicy.wall(layout, c.wallWidthMm(), c.wallHeightMm(), c.xMm(), c.yMm());
        if (!v.isEmpty()) {
            throw DesignProblem.rejected("WALL_INVALID", "The wall was not saved", v);
        }
        layout.placeOnWall(c.wallWidthMm(), c.wallHeightMm(), c.xMm(), c.yMm());
        design.touch();
        return layout;
    }

    public Zone limitZone(String designId, long zoneId, DesignCommands.LimitZone c) {
        DesignTemplate design = editable(designId);
        Zone zone = zone(design, zoneId);
        List<String> v = DesignFactsPolicy.limits(zone, c.minWidthMm(), c.maxWidthMm(), c.minHeightMm(), c.maxHeightMm());
        if (!v.isEmpty()) {
            throw DesignProblem.rejected("ZONE_LIMITS_INVALID", "The Zone limits were not saved", v);
        }
        zone.limit(c.minWidthMm(), c.maxWidthMm(), c.minHeightMm(), c.maxHeightMm());
        design.touch();
        return zone;
    }

    public Placement offerColours(String designId, long placementId, DesignCommands.OfferColours c) {
        DesignTemplate design = editable(designId);
        Placement placement = placement(design, placementId);
        List<String> v = skuValidator.checkOfferedColours("Placement of " + placement.getSkuId(), placement.getSkuId(),
                placement.getClassification(), c.skuIds());
        if (!v.isEmpty()) {
            throw DesignProblem.rejected("COLOURS_INVALID", "The offered colours were not saved", v);
        }
        placement.offerColours(c.skuIds());
        design.touch();
        return placement;
    }

    // ------------------------------------------------------------------ furniture and decor lights on the wall (step 3B)

    public WallItem addWallItem(String designId, long layoutId, DesignCommands.WallItemCommand c) {
        DesignTemplate design = editable(designId);
        Layout layout = layout(design, layoutId);
        validateWallItem(layout, c, null);
        design.touch();
        return wallItems.save(new WallItem(layoutId, c.skuId(), c.xMm(), c.yMm(), c.required(), c.clearOfFittings(),
                c.notes()));
    }

    public WallItem updateWallItem(String designId, long wallItemId, DesignCommands.WallItemCommand c) {
        DesignTemplate design = editable(designId);
        WallItem item = wallItem(design, wallItemId);
        validateWallItem(layout(design, item.getLayoutId()), c, wallItemId);
        item.update(c.skuId(), c.xMm(), c.yMm(), c.required(), c.clearOfFittings(), c.notes());
        design.touch();
        return item;
    }

    public void deleteWallItem(String designId, long wallItemId) {
        DesignTemplate design = editable(designId);
        wallItems.delete(wallItem(design, wallItemId));
        design.touch();
    }

    private void validateWallItem(Layout layout, DesignCommands.WallItemCommand c, Long replacing) {
        List<String> v = new ArrayList<>();
        if (!layout.onWall()) {
            v.add("State the wall of layout " + layout.getLabel() + " before placing furniture on it");
        }
        if (c.required() == null) {
            v.add("Mark the item as required or optional");
        }
        if (c.xMm() == null || c.yMm() == null) {
            v.add("Give the item's position on the wall");
        }
        List<WallItem> others = wallItems.findByLayoutIdInOrderByWallItemId(List.of(layout.getLayoutId())).stream()
                .filter(i -> !i.getWallItemId().equals(replacing)).toList();
        Set<String> ids = others.stream().map(WallItem::getSkuId).collect(Collectors.toCollection(HashSet::new));
        ids.add(Objects.requireNonNullElse(c.skuId(), ""));
        Map<String, ProductSpecification> specs = skuValidator.load(ids);
        skuValidator.check("Wall item", c.skuId(), ADD_ON, specs, v);
        checkSize(c.skuId(), specs, v);
        if (v.isEmpty()) {
            List<WallItemRules.Item> items = new ArrayList<>(sized(others, specs));
            items.add(item(c.skuId(), c.xMm(), c.yMm(), specs));
            v.addAll(WallItemRules.check(layout.getLabel(), layout.getWallWidthMm(), layout.getWallHeightMm(), items));
        }
        if (!v.isEmpty()) {
            throw DesignProblem.rejected("WALL_ITEM_INVALID", "The item was not placed on the wall", v);
        }
    }

    private static void checkSize(String skuId, Map<String, ProductSpecification> specs, List<String> v) {
        ProductSpecification s = specs.get(skuId);
        if (s != null && (s.widthMm() == null || s.heightMm() == null)) {
            v.add("Wall item: " + skuId + " has no width or height recorded, so it cannot be checked; Admin must enter it");
        }
    }

    /** Items whose product has a recorded size; one without a size is reported by {@link #checkSize}. */
    private static List<WallItemRules.Item> sized(List<WallItem> items, Map<String, ProductSpecification> specs) {
        return items.stream().filter(i -> {
            ProductSpecification s = specs.get(i.getSkuId());
            return s != null && s.widthMm() != null && s.heightMm() != null;
        }).map(i -> item(i.getSkuId(), i.getXMm(), i.getYMm(), specs)).toList();
    }

    private static WallItemRules.Item item(String skuId, BigDecimal x, BigDecimal y,
                                           Map<String, ProductSpecification> specs) {
        ProductSpecification s = specs.get(skuId);
        return new WallItemRules.Item(skuId, x, y, s.widthMm(), s.heightMm(), s.clearance());
    }

    /** Lights or trims changed: every "does not block lights or trims" check must be made again. */
    private void recheckWallItems(DesignTemplate design) {
        wallItemsOf(design).forEach(WallItem::recheckFittings);
    }

    private List<WallItem> wallItemsOf(DesignTemplate design) {
        return wallItems.findByLayoutIdInOrderByWallItemId(layouts.findByDesignIdOrderByPosition(design.getDesignId())
                .stream().map(Layout::getLayoutId).toList());
    }

    /** What the wall items and the lighting products still need before publication. */
    private List<String> wallAndLightingBlockers(DesignTemplate design, List<Layout> designLayouts,
                                                 List<WallItem> items, List<Placement> designPlacements,
                                                 List<ReferenceBomLine> lines, Map<String, ProductSpecification> specs) {
        List<String> v = new ArrayList<>();
        designPlacements.stream().filter(p -> ADD_ON.equals(p.getClassification())).map(Placement::getSkuId).distinct()
                .forEach(id -> v.add("Add-on " + id + " is placed in a Zone; place it on the wall instead (BR-30)"));
        lines.stream().filter(l -> ADD_ON.equals(l.getClassification()) && l.getZoneId() != null)
                .forEach(l -> v.add("Reference BOM line " + l.getLineNo() + ": add-on " + l.getSkuId()
                        + " belongs to the wall, so the line must not name a Zone (BR-30)"));

        // Lighting: every OPTION product states what it is, and a light must be of the design's one lighting type.
        Set<String> options = new TreeSet<>();
        designPlacements.stream().filter(p -> OPTION.equals(p.getClassification())).forEach(p -> options.add(p.getSkuId()));
        lines.stream().filter(l -> OPTION.equals(l.getClassification())).forEach(l -> options.add(l.getSkuId()));
        for (String id : options) {
            ProductSpecification s = specs.get(id);
            if (s != null && s.optionLighting() == null) {
                v.add("OPTION product " + id + " does not state whether it is part of a Profile or Cove light; Admin must "
                        + "record it");
            } else if (s != null && s.optionLighting() != OptionLighting.NOT_A_LIGHT && design.getLightingType() != null
                    && !s.optionLighting().name().equals(design.getLightingType().name())) {
                v.add("The design states lighting type " + design.getLightingType() + ", but " + id + " is a "
                        + s.optionLighting() + " light");
            }
        }

        boolean fittings = (design.getLightingType() != null && design.getLightingType() != LightingType.NONE)
                || Stream.concat(designPlacements.stream().map(Placement::getSkuId),
                        lines.stream().map(ReferenceBomLine::getSkuId))
                .anyMatch(id -> role(specs, id) == ProductRole.SUPPORTING_PRODUCT);
        for (Layout l : designLayouts) {
            List<WallItem> own = items.stream().filter(i -> i.getLayoutId().equals(l.getLayoutId())).toList();
            for (WallItem i : own) {
                skuValidator.check("Wall item", i.getSkuId(), ADD_ON, specs, v);
                checkSize(i.getSkuId(), specs, v);
                if (fittings && !i.isClearOfFittings()) {
                    v.add("Wall item " + i.getSkuId() + ": confirm that it does not block the installation, access or use "
                            + "of lights and trims");
                }
            }
            if (l.onWall()) {
                v.addAll(WallItemRules.check(l.getLabel(), l.getWallWidthMm(), l.getWallHeightMm(), sized(own, specs)));
            }
        }
        return v;
    }

    // ------------------------------------------------------------------ layout & geometry

    public Layout resize(String designId, long layoutId, DesignCommands.ResizeLayout c) {
        DesignTemplate design = editable(designId);
        Layout layout = layout(design, layoutId);
        if (c.widthMm() == null || c.heightMm() == null || c.widthMm().signum() <= 0 || c.heightMm().signum() <= 0
                || c.widthMm().compareTo(BigDecimal.valueOf(100_000)) > 0
                || c.heightMm().compareTo(BigDecimal.valueOf(100_000)) > 0) {
            throw DesignProblem.rejected("LAYOUT_INVALID", "Layout width and height must be between 0 and 100 000 mm", List.of());
        }
        if (c.widthMm().compareTo(layout.getWidthMm()) == 0 && c.heightMm().compareTo(layout.getHeightMm()) == 0) {
            return layout;
        }
        resetGeometry(layout, c.confirmReset());
        layout.resize(c.widthMm(), c.heightMm());
        design.touch();
        return layout;
    }

    public DxfDocument uploadDxf(String designId, long layoutId, String fileName, byte[] content) {
        DesignTemplate design = editable(designId);
        Layout layout = layout(design, layoutId);
        if (content.length == 0) {
            throw DesignProblem.rejected("DXF_INVALID", "The DXF file is empty", List.of());
        }
        DxfDocument doc = parseDxf(content);
        String key = dxfKey(designId, layout.getLayoutId());
        storage.put(StorageOwner.DESIGN, key, content, "application/dxf");
        layout.attachDxf(key, fileName == null ? "source.dxf" : fileName);
        design.touch();
        return doc;
    }

    @Transactional(readOnly = true)
    public DxfDocument dxf(String designId, long layoutId) {
        Layout layout = layout(get(designId), layoutId);
        if (layout.getDxfStorageKey() == null) {
            return new DxfDocument(GeometryInput.SourceUnit.MILLIMETRES, false, List.of());
        }
        byte[] content = storage.get(StorageOwner.DESIGN, layout.getDxfStorageKey())
                .orElseThrow(() -> DesignProblem.notFound("Stored DXF"));
        return parseDxf(content);
    }

    /**
     * Runs the Geometry Processing Engine on the Layout boundary plus the selected DXF entities, then performs the
     * Face → Zone association. Atomic: on any rejection nothing is changed (GR-80).
     */
    public Layout processGeometry(String designId, long layoutId, DesignCommands.ProcessGeometry c) {
        DesignTemplate design = editable(designId);
        Layout layout = layout(design, layoutId);

        List<GeometryInput.Primitive> primitives = List.of();
        GeometryInput.SourceUnit unit = c.unit() == null ? GeometryInput.SourceUnit.MILLIMETRES : c.unit();
        if (!c.entityIds().isEmpty()) {
            if (layout.getDxfStorageKey() == null) {
                throw DesignProblem.rejected("DXF_REQUIRED", "Upload a DXF before selecting dividing geometry", List.of());
            }
            DxfDocument doc = dxf(designId, layoutId);
            if (c.unit() == null) {
                unit = doc.unit();
            }
            List<String> problems = new ArrayList<>();
            primitives = DxfParser.select(doc, c.entityIds(), problems);
            if (!problems.isEmpty()) {
                throw DesignProblem.rejected("DXF_SELECTION_INVALID", "The selected DXF entities are not valid", problems);
            }
        }

        GeometryInput input = new GeometryInput(layout.getWidthMm().doubleValue(), layout.getHeightMm().doubleValue(),
                unit, c.originX(), c.originY(), primitives);
        ValidatedGeometry geometry;
        try {
            geometry = engine.process(input);
        } catch (GeometryRejectedException e) {
            throw DesignProblem.rejected("GEOMETRY_REJECTED",
                    "The candidate geometry failed validation; nothing was released (GR-80)",
                    e.errors().stream().map(err -> "Stage " + err.stage() + " · " + err.code() + " · " + err.message()).toList());
        }
        List<String> associationViolations = ZoneAssociation.check(geometry);
        if (!associationViolations.isEmpty()) {
            throw DesignProblem.rejected("ZONE_ASSOCIATION_REJECTED", "Face-to-Zone association rejected",
                    associationViolations);
        }

        resetGeometry(layout, c.confirmReset());
        List<Zone> created = zones.saveAll(ZoneAssociation.associate(layout.getLayoutId(), geometry));
        Map<String, Object> inputRecord = new LinkedHashMap<>();
        inputRecord.put("entityIds", c.entityIds());
        inputRecord.put("unit", unit.name());
        inputRecord.put("originX", c.originX());
        inputRecord.put("originY", c.originY());
        ValidatedGeometry.Stats s = geometry.stats();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("vertices", s.vertices());
        stats.put("edges", s.edges());
        stats.put("halfEdges", s.halfEdges());
        stats.put("faces", s.faces());
        stats.put("boundedFaces", s.boundedFaces());
        stats.put("eulerCharacteristic", s.eulerCharacteristic());
        stats.put("layoutAreaMm2", s.layoutAreaMm2());
        stats.put("boundedFaceAreaMm2", s.boundedFaceAreaMm2());
        stats.put("inputSegments", s.inputSegments());
        stats.put("atomicSegments", s.atomicSegments());
        stats.put("zones", created.size());
        layout.recordValidatedGeometry(geometry.fingerprint(), inputRecord, stats, geometry.warnings());
        design.touch();
        return layout;
    }

    /** Clearing geometry removes its Zones; their Placements and Zone-level BOM lines go with them. */
    private void resetGeometry(Layout layout, boolean confirmed) {
        List<Zone> existing = zones.findByLayoutIdOrderByFaceIndex(layout.getLayoutId());
        if (existing.isEmpty()) {
            layout.clearGeometry();
            return;
        }
        List<Long> zoneIds = existing.stream().map(Zone::getZoneId).toList();
        long dependent = placements.countByZoneIdIn(zoneIds) + bomLines.countByLayoutId(layout.getLayoutId());
        if (dependent > 0 && !confirmed) {
            throw DesignProblem.conflict("GEOMETRY_RESET_REQUIRED", "Layout " + layout.getLabel() + " has " + dependent
                    + " Placement(s) or Reference BOM line(s) that depend on its Zones; confirm the reset to continue");
        }
        wallItems.findByLayoutIdInOrderByWallItemId(List.of(layout.getLayoutId())).forEach(WallItem::recheckFittings);
        bomLines.deleteAllForLayout(layout.getLayoutId());
        em.flush();
        zones.deleteAll(existing);
        em.flush();
        layout.clearGeometry();
    }

    // ------------------------------------------------------------------ placements

    public Placement addPlacement(String designId, long zoneId, DesignCommands.PlacementCommand c) {
        DesignTemplate design = editable(designId);
        Zone zone = zone(design, zoneId);
        Placement placement = new Placement(zone.getZoneId(), c.skuId(), c.classification(), c.xMm(), c.yMm(), c.notes());
        validatePlacement(design, placement, null);
        recheckWallItems(design);
        design.touch();
        return placements.save(placement);
    }

    public Placement updatePlacement(String designId, long placementId, DesignCommands.PlacementCommand c) {
        DesignTemplate design = editable(designId);
        Placement placement = placement(design, placementId);
        Placement candidate = new Placement(placement.getZoneId(), c.skuId(), c.classification(), c.xMm(), c.yMm(), c.notes());
        validatePlacement(design, candidate, placementId);
        placement.update(c.skuId(), c.classification(), c.xMm(), c.yMm(), c.notes());
        recheckWallItems(design);
        design.touch();
        return placement;
    }

    public void deletePlacement(String designId, long placementId) {
        DesignTemplate design = editable(designId);
        placements.delete(placement(design, placementId));
        recheckWallItems(design);
        design.touch();
    }

    private void validatePlacement(DesignTemplate design, Placement candidate, Long replacing) {
        List<String> v = new ArrayList<>();
        var specs = skuValidator.load(Set.of(Objects.requireNonNullElse(candidate.getSkuId(), "")));
        if (candidate.getClassification() == null) {
            v.add("Placement classification is required");
        } else if (ADD_ON.equals(candidate.getClassification())) {
            v.add("Furniture and decor lights (ADD-ON) are placed on the wall, not in a Zone (BR-30)");
        } else {
            skuValidator.check("Placement", candidate.getSkuId(), candidate.getClassification(), specs, v);
        }
        Zone zone = zones.findById(candidate.getZoneId()).orElseThrow();
        if (candidate.getXMm() != null && candidate.getYMm() != null && !insidePolygon(zone,
                candidate.getXMm().doubleValue(), candidate.getYMm().doubleValue())) {
            v.add("Placement position must lie inside Zone " + zone.getLabel());
        }
        if (v.isEmpty()) {
            List<PlacementRules.PlacementFact> facts = new ArrayList<>(placementFacts(design, replacing));
            Layout layout = layouts.findById(zone.getLayoutId()).orElseThrow();
            facts.add(new PlacementRules.PlacementFact(layout.getLabel(), zone.getLabel(), candidate.getSkuId(),
                    candidate.getClassification(), role(specs, candidate.getSkuId())));
            v.addAll(PlacementRules.check(facts));
        }
        if (!v.isEmpty()) {
            throw DesignProblem.rejected("PLACEMENT_INVALID", "The placement violates Design rules", v);
        }
    }

    private List<PlacementRules.PlacementFact> placementFacts(DesignTemplate design, Long excluding) {
        Map<Long, Layout> layoutById = layouts.findByDesignIdOrderByPosition(design.getDesignId()).stream()
                .collect(Collectors.toMap(Layout::getLayoutId, Function.identity()));
        Map<Long, Zone> zoneById = zones.findByLayoutIdInOrderByLayoutIdAscFaceIndexAsc(layoutById.keySet()).stream()
                .collect(Collectors.toMap(Zone::getZoneId, Function.identity()));
        List<Placement> all = placements.findByZoneIdInOrderByPlacementId(zoneById.keySet());
        Map<String, ProductSpecification> specs = skuValidator.load(all.stream().map(Placement::getSkuId)
                .collect(Collectors.toSet()));
        return all.stream()
                .filter(p -> !p.getPlacementId().equals(excluding))
                .map(p -> {
                    Zone z = zoneById.get(p.getZoneId());
                    return new PlacementRules.PlacementFact(layoutById.get(z.getLayoutId()).getLabel(), z.getLabel(),
                            p.getSkuId(), p.getClassification(), role(specs, p.getSkuId()));
                }).toList();
    }

    private static ProductRole role(Map<String, ProductSpecification> specs, String skuId) {
        ProductSpecification spec = specs.get(skuId);
        return spec == null ? null : spec.primaryRole();
    }

    static boolean insidePolygon(Zone zone, double x, double y) {
        List<List<Double>> poly = zone.getPolygon();
        boolean inside = false;
        for (int i = 0, j = poly.size() - 1; i < poly.size(); j = i++) {
            double xi = poly.get(i).get(0), yi = poly.get(i).get(1);
            double xj = poly.get(j).get(0), yj = poly.get(j).get(1);
            // On-boundary points count as inside.
            double cross = (xj - xi) * (y - yi) - (yj - yi) * (x - xi);
            if (Math.abs(cross) < 1e-6 && Math.min(xi, xj) - 1e-6 <= x && x <= Math.max(xi, xj) + 1e-6
                    && Math.min(yi, yj) - 1e-6 <= y && y <= Math.max(yi, yj) + 1e-6) {
                return true;
            }
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) {
                inside = !inside;
            }
        }
        return inside;
    }

    // ------------------------------------------------------------------ reference BOM

    /** Validates a candidate Reference BOM without saving it. */
    @Transactional(readOnly = true)
    public BomCalculationResult previewReferenceBom(String designId, List<DesignCommands.ReferenceBomLineCommand> lines) {
        DesignTemplate design = get(designId);
        rejectMalformed(lines);
        List<String> structural = new ArrayList<>();
        List<ReferenceBomValidation.LineInput> inputs = toInputs(design, lines, structural);
        Map<String, ProductSpecification> specs = skuValidator.load(lines.stream()
                .map(DesignCommands.ReferenceBomLineCommand::skuId).filter(Objects::nonNull).toList());
        BomCalculationResult result = bomValidation.calculate(designId, inputs, specs);
        List<BomCalculationResult.Violation> extra = new ArrayList<>(result.violations());
        structural.forEach(m -> extra.add(new BomCalculationResult.Violation("STRUCTURE",
                BomCalculationResult.Level.LINE, null, null, m)));
        for (DesignCommands.ReferenceBomLineCommand l : lines) {
            List<String> skuProblems = new ArrayList<>();
            skuValidator.check("Line " + l.lineNo(), l.skuId(), null, specs, skuProblems);
            skuProblems.stream().filter(m -> !m.contains("classification is required"))
                    .forEach(m -> extra.add(new BomCalculationResult.Violation("SKU_REFERENCE",
                            BomCalculationResult.Level.LINE, null, String.valueOf(l.lineNo()), m)));
        }
        return new BomCalculationResult(result.bomLabel(), result.totals(), extra);
    }

    /**
     * Rejects request lines that cannot be interpreted at all (D-01, D-02): a null line element or a classification
     * that is not one of PRIMARY, OPTION, ADD_ON. Answered with a 422 problem in the design module's own format
     * before any conversion, instead of an unhandled server error. A missing classification stays permitted here;
     * whether it is allowed for the SKU is decided by the existing Reference BOM validation.
     */
    private static void rejectMalformed(List<DesignCommands.ReferenceBomLineCommand> lines) {
        List<String> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            DesignCommands.ReferenceBomLineCommand l = lines.get(i);
            if (l == null) {
                problems.add("Entry " + (i + 1) + " of the lines list is empty");
            } else if (!ReferenceBomValidation.isKnownClassification(l.classification())) {
                problems.add("Line " + l.lineNo() + ": classification '" + l.classification()
                        + "' is not one of " + ReferenceBomValidation.KNOWN_CLASSIFICATIONS);
            }
        }
        if (!problems.isEmpty()) {
            throw DesignProblem.rejected("REFERENCE_BOM_INVALID", "The Reference BOM request is malformed", problems);
        }
    }

    /** Replaces the Reference BOM. Validated on save; an invalid BOM is rejected by the design module (BR-102). */
    public List<ReferenceBomLine> saveReferenceBom(String designId, List<DesignCommands.ReferenceBomLineCommand> lines) {
        DesignTemplate design = editable(designId);
        BomCalculationResult result = previewReferenceBom(designId, lines);
        if (!result.valid()) {
            throw DesignProblem.rejected("REFERENCE_BOM_INVALID", "The Reference BOM was not saved",
                    ReferenceBomValidation.describe(result));
        }
        bomLines.deleteAllForDesign(designId);
        List<ReferenceBomLine> saved = bomLines.saveAll(lines.stream()
                .map(l -> new ReferenceBomLine(designId, l.lineNo(), layoutIdOf(design, l), l.zoneId(), l.skuId(),
                        l.classification(), l.quantity(), l.unit(), l.primaryAnchorLineNo(), l.notes()))
                .toList());
        design.touch();
        return saved;
    }

    private Long layoutIdOf(DesignTemplate design, DesignCommands.ReferenceBomLineCommand l) {
        if (l.layoutId() != null || l.zoneId() == null) {
            return l.layoutId();
        }
        return zone(design, l.zoneId()).getLayoutId();
    }

    private List<ReferenceBomValidation.LineInput> toInputs(DesignTemplate design,
                                                            List<DesignCommands.ReferenceBomLineCommand> lines,
                                                            List<String> problems) {
        Map<Long, Layout> layoutById = layouts.findByDesignIdOrderByPosition(design.getDesignId()).stream()
                .collect(Collectors.toMap(Layout::getLayoutId, Function.identity()));
        Map<Long, Zone> zoneById = zones.findByLayoutIdInOrderByLayoutIdAscFaceIndexAsc(layoutById.keySet()).stream()
                .collect(Collectors.toMap(Zone::getZoneId, Function.identity()));
        Set<Integer> numbers = new HashSet<>();
        List<ReferenceBomValidation.LineInput> out = new ArrayList<>();
        for (DesignCommands.ReferenceBomLineCommand l : lines) {
            if (l.lineNo() <= 0 || !numbers.add(l.lineNo())) {
                problems.add("Line number " + l.lineNo() + " must be positive and unique");
            }
            String layoutLabel = null;
            String zoneLabel = null;
            Long layoutId = l.layoutId();
            if (l.zoneId() != null) {
                Zone z = zoneById.get(l.zoneId());
                if (z == null) {
                    problems.add("Line " + l.lineNo() + ": Zone " + l.zoneId() + " is not part of this design");
                } else {
                    zoneLabel = z.getLabel();
                    if (layoutId != null && !layoutId.equals(z.getLayoutId())) {
                        problems.add("Line " + l.lineNo() + ": Zone does not belong to the given Layout");
                    }
                    layoutId = z.getLayoutId();
                }
            }
            if (layoutId != null) {
                Layout layout = layoutById.get(layoutId);
                if (layout == null) {
                    problems.add("Line " + l.lineNo() + ": Layout " + layoutId + " is not part of this design");
                } else {
                    layoutLabel = layout.getLabel();
                }
            }
            out.add(new ReferenceBomValidation.LineInput(l.lineNo(), layoutLabel, zoneLabel, l.skuId(),
                    l.classification(), l.quantity(), l.unit(), l.primaryAnchorLineNo()));
        }
        return out;
    }

    // ------------------------------------------------------------------ publication

    /** Publishes a draft, or offers a withdrawn design again unchanged under the same publication reference. */
    public DesignTemplate publish(String designId) {
        // DP-1: the lock is taken before the state check and held through validation and the publication write, so
        // the validated state is the published state, and an edit that was waiting sees PUBLISHED and is refused.
        DesignTemplate design = getForUpdate(designId);
        if (design.getStatus() == DesignStatus.PUBLISHED) {
            throw DesignProblem.conflict("ALREADY_PUBLISHED", "The design is already published");
        }
        // AB-01: Product locks the roles first, in this transaction, so validation uses roles that can no longer change.
        // Any refusal below rolls the locks back with the publication.
        List<String> lockProblems = List.of();
        try {
            roleLocks.lockForPublication(primarySkuIds(design));
        } catch (ProductRoleLockApi.RoleLockRejected e) {
            lockProblems = e.reasons();
        }
        List<String> blockers = publicationBlockers(design);
        if (blockers.isEmpty()) {
            blockers = lockProblems;
        }
        if (!blockers.isEmpty()) {
            throw DesignProblem.rejected("PUBLICATION_BLOCKED", "The design cannot be published yet", blockers);
        }
        design.publish();
        return design;
    }

    /** SKUs the design uses or offers as PRIMARY: placements, their colours and the Reference BOM (ADR-Q1). */
    private Set<String> primarySkuIds(DesignTemplate design) {
        Set<Long> layoutIds = layouts.findByDesignIdOrderByPosition(design.getDesignId()).stream()
                .map(Layout::getLayoutId).collect(Collectors.toSet());
        Set<Long> zoneIds = zones.findByLayoutIdInOrderByLayoutIdAscFaceIndexAsc(layoutIds).stream()
                .map(Zone::getZoneId).collect(Collectors.toSet());
        Set<String> out = new HashSet<>();
        placements.findByZoneIdInOrderByPlacementId(zoneIds).stream()
                .filter(p -> PRIMARY.equals(p.getClassification())).forEach(p -> {
                    out.add(p.getSkuId());
                    out.addAll(p.getOfferedColours());
                });
        bomLines.findByDesignIdOrderByLineNo(design.getDesignId()).stream()
                .filter(l -> PRIMARY.equals(l.getClassification())).forEach(l -> out.add(l.getSkuId()));
        return out;
    }

    /** Withdraws a design: new projects cannot select it, its content stays locked, existing projects keep it. */
    public DesignTemplate unpublish(String designId) {
        DesignTemplate design = getForUpdate(designId);
        if (design.getStatus() != DesignStatus.PUBLISHED) {
            throw DesignProblem.conflict("NOT_PUBLISHED", "The design is not published");
        }
        design.unpublish();
        return design;
    }

    @Transactional(readOnly = true)
    public List<String> publicationBlockers(DesignTemplate design) {
        List<Layout> designLayouts = layouts.findByDesignIdOrderByPosition(design.getDesignId());
        Map<Long, List<Zone>> zonesByLayout = zones.findByLayoutIdInOrderByLayoutIdAscFaceIndexAsc(
                        designLayouts.stream().map(Layout::getLayoutId).toList()).stream()
                .collect(Collectors.groupingBy(Zone::getLayoutId));
        List<Long> zoneIds = zonesByLayout.values().stream().flatMap(List::stream).map(Zone::getZoneId).toList();
        List<Placement> designPlacements = placements.findByZoneIdInOrderByPlacementId(zoneIds);
        List<ReferenceBomLine> lines = bomLines.findByDesignIdOrderByLineNo(design.getDesignId());
        List<String> blockers = new ArrayList<>(PublicationPolicy.structuralBlockers(designLayouts, zonesByLayout,
                designPlacements.size(), lines.size()));
        blockers.addAll(DesignFactsPolicy.missingOrInvalid(design, designLayouts, zonesByLayout));
        if (!design.isPublicationContentVerified()) {
            blockers.add("This design was withdrawn before published designs were locked, so its content may differ "
                    + "from publication " + design.getPublicationReference() + "; copy it as a new design instead");
        }

        Set<String> skuIds = new HashSet<>();
        designPlacements.forEach(p -> skuIds.add(p.getSkuId()));
        lines.forEach(l -> skuIds.add(l.getSkuId()));
        List<WallItem> designItems = wallItemsOf(design);
        designItems.forEach(i -> skuIds.add(i.getSkuId()));
        Map<String, ProductSpecification> specs = skuValidator.load(skuIds);
        for (Placement p : designPlacements) {
            skuValidator.check("Placement " + p.getPlacementId(), p.getSkuId(), p.getClassification(), specs, blockers);
            blockers.addAll(skuValidator.checkOfferedColours("Placement of " + p.getSkuId(), p.getSkuId(),
                    p.getClassification(), p.getOfferedColours()));
        }
        // Contract 1 (C3): an add-on needs a recorded clearance, or a recorded "not needed". Missing is never a pass.
        Set<String> addOns = new TreeSet<>();
        designPlacements.stream().filter(p -> ADD_ON.equals(p.getClassification())).forEach(p -> addOns.add(p.getSkuId()));
        lines.stream().filter(l -> ADD_ON.equals(l.getClassification())).forEach(l -> addOns.add(l.getSkuId()));
        designItems.forEach(i -> addOns.add(i.getSkuId()));
        blockers.addAll(wallAndLightingBlockers(design, designLayouts, designItems, designPlacements, lines, specs));
        for (String skuId : addOns) {
            ProductSpecification spec = specs.get(skuId);
            if (spec != null && spec.clearance() == null) {
                blockers.add("Add-on " + skuId + " has no clearance recorded; Admin must enter it, or record that none "
                        + "is needed");
            }
        }
        // Level B (OD-Q33): the complete design is re-validated, including Zone completeness.
        List<PlacementRules.PlacementFact> facts = placementFacts(design, null);
        blockers.addAll(PlacementRules.check(facts));
        Map<Long, String> layoutLabels = designLayouts.stream()
                .collect(Collectors.toMap(Layout::getLayoutId, Layout::getLabel));
        List<PlacementRules.ZoneKey> zoneKeys = zonesByLayout.values().stream().flatMap(List::stream)
                .map(z -> new PlacementRules.ZoneKey(layoutLabels.get(z.getLayoutId()), z.getLabel())).toList();
        blockers.addAll(PlacementRules.completeness(zoneKeys, facts));
        if (!lines.isEmpty()) {
            List<DesignCommands.ReferenceBomLineCommand> commands = lines.stream()
                    .map(l -> new DesignCommands.ReferenceBomLineCommand(l.getLineNo(), l.getLayoutId(), l.getZoneId(),
                            l.getSkuId(), l.getClassification(), l.getQuantity(), l.getUnit(),
                            l.getPrimaryAnchorLineNo(), l.getNotes()))
                    .toList();
            blockers.addAll(ReferenceBomValidation.describe(previewReferenceBom(design.getDesignId(), commands)));
        }
        return blockers;
    }

    // ------------------------------------------------------------------ lookups

    @Transactional(readOnly = true)
    public DesignTemplate get(String designId) {
        return designs.findById(designId).orElseThrow(() -> DesignProblem.notFound("Design " + designId));
    }

    /** Loads the design with its row lock held to the end of the transaction (DP-1). */
    private DesignTemplate getForUpdate(String designId) {
        return designs.findByIdForUpdate(designId).orElseThrow(() -> DesignProblem.notFound("Design " + designId));
    }

    /**
     * Loads the design under its row lock and checks that it may be edited. Every design mutation starts here, so
     * an edit and a publication on the same design cannot interleave: an edit that holds the lock completes before
     * publication validates, and an edit that waited for a publication sees PUBLISHED and is refused (DP-1).
     * Withdrawn designs stay locked: a publication reference always means the same content.
     */
    private DesignTemplate editable(String designId) {
        DesignTemplate design = getForUpdate(designId);
        if (!design.editable()) {
            // Design Truth that has been published is never modified in place (§19.3 #6).
            throw DesignProblem.conflict("DESIGN_PUBLISHED",
                    "A design that has been published cannot be modified; copy it as a new design to make changes");
        }
        return design;
    }

    private Layout layout(DesignTemplate design, long layoutId) {
        return layouts.findById(layoutId).filter(l -> l.getDesignId().equals(design.getDesignId()))
                .orElseThrow(() -> DesignProblem.notFound("Layout " + layoutId));
    }

    private Zone zone(DesignTemplate design, long zoneId) {
        Zone zone = zones.findById(zoneId).orElseThrow(() -> DesignProblem.notFound("Zone " + zoneId));
        layout(design, zone.getLayoutId());
        return zone;
    }

    private Placement placement(DesignTemplate design, long placementId) {
        Placement p = placements.findById(placementId).orElseThrow(() -> DesignProblem.notFound("Placement " + placementId));
        zone(design, p.getZoneId());
        return p;
    }

    private WallItem wallItem(DesignTemplate design, long wallItemId) {
        WallItem i = wallItems.findById(wallItemId).orElseThrow(() -> DesignProblem.notFound("Wall item " + wallItemId));
        layout(design, i.getLayoutId());
        return i;
    }

    private DxfDocument parseDxf(byte[] content) {
        try {
            return dxfParser.parse(content);
        } catch (DxfParser.DxfFormatException e) {
            throw DesignProblem.rejected("DXF_INVALID", "The DXF file could not be read", List.of(e.getMessage()));
        }
    }

    private static String currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? null : auth.getName();
    }
}
