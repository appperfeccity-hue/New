package com.perfeccity.wallcraft.project.internal.service;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult;
import com.perfeccity.wallcraft.design.api.PublishedDesignApi;
import com.perfeccity.wallcraft.design.api.ReferenceBomApi;
import com.perfeccity.wallcraft.infrastructure.api.PdfRenderingApi;
import com.perfeccity.wallcraft.product.api.ProductQueryApi;
import com.perfeccity.wallcraft.product.api.ProductSpecification;
import com.perfeccity.wallcraft.project.internal.actualbom.ActualBomLine;
import com.perfeccity.wallcraft.project.internal.actualbom.ActualBomValidation;
import com.perfeccity.wallcraft.project.internal.adaptations.SiteAdaptation;
import com.perfeccity.wallcraft.project.internal.configuration.ProjectConfiguration;
import com.perfeccity.wallcraft.project.internal.dimensions.ProjectLayout;
import com.perfeccity.wallcraft.project.internal.lifecycle.ActualBomState;
import com.perfeccity.wallcraft.project.internal.persistence.ActualBomLineRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectConfigurationRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectLayoutRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectPlacementRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectTpsDocumentRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectColourRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectWallItemRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectZoneRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProtectedProductRepository;
import com.perfeccity.wallcraft.project.internal.persistence.SiteAdaptationRepository;
import com.perfeccity.wallcraft.project.internal.placement.ActualPlacementRules;
import com.perfeccity.wallcraft.project.internal.check.ProjectCheck;
import com.perfeccity.wallcraft.project.internal.placement.ProjectColour;
import com.perfeccity.wallcraft.project.internal.placement.ProjectPlacement;
import com.perfeccity.wallcraft.project.internal.placement.ProjectWallItem;
import com.perfeccity.wallcraft.project.internal.quotation.QuotationList;
import com.perfeccity.wallcraft.project.internal.source.ProjectZone;
import com.perfeccity.wallcraft.project.internal.source.SourceDesignResolver;
import com.perfeccity.wallcraft.project.internal.tpsassociation.ProjectTpsDocument;
import com.perfeccity.wallcraft.project.internal.tpsassociation.ProtectedProduct;
import com.perfeccity.wallcraft.project.internal.tpsassociation.TpsRequestFactory;
import com.perfeccity.wallcraft.tps.api.TpsDocumentReference;
import com.perfeccity.wallcraft.tps.api.TpsGenerationApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Project Truth business rules (Consultant authority). */
@Service
@Transactional
public class ProjectService {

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
    private final ProductQueryApi products;
    private final ActualBomValidation bomValidation;
    private final TpsGenerationApi tps;
    private final ProtectedProductRepository protectedProducts;
    private final PdfRenderingApi pdf;

    public ProjectService(ProjectConfigurationRepository projects, ProjectLayoutRepository layouts,
                          ProjectZoneRepository zones, ProjectPlacementRepository placements,
                          ProjectWallItemRepository wallItems, ProjectColourRepository colours, ProjectCheck check,
                          SiteAdaptationRepository adaptations, ActualBomLineRepository bomLines,
                          ProjectTpsDocumentRepository tpsDocuments, SourceDesignResolver sourceDesigns,
                          ProductQueryApi products, ActualBomValidation bomValidation, TpsGenerationApi tps,
                          ProtectedProductRepository protectedProducts, PdfRenderingApi pdf) {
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
        this.products = products;
        this.bomValidation = bomValidation;
        this.tps = tps;
        this.protectedProducts = protectedProducts;
        this.pdf = pdf;
    }

    // ------------------------------------------------------------------ instantiation

    /**
     * Instantiates a published Design Template. Only published designs can be consumed (control parameter
     * DESIGN_PUBLISHED, CPD-06). The source design is read, never modified (BR-43, AC-03).
     */
    public ProjectConfiguration create(ProjectCommands.CreateProject c) {
        if (c.name() == null || c.name().isBlank()) {
            throw ProjectProblem.rejected("PROJECT_INVALID", "Project name is required", List.of());
        }
        PublishedDesignApi.PublishedDesign design = sourceDesigns.published(c.designId())
                .orElseThrow(() -> ProjectProblem.rejected("DESIGN_NOT_PUBLISHED",
                        "Only a published Design Template can be instantiated", List.of()));
        if (!design.reference().selectable()) {
            throw ProjectProblem.rejected("DESIGN_INCOMPLETE", "This design was published before designs had to state "
                    + "their wall purpose, room, lighting, wall size and Zone limits. The Designer must copy it, "
                    + "complete the copy and publish that", List.of());
        }
        requireSameWall(design, c.wallPurpose(), c.wallType());
        String id = String.format("PRJ-%05d", projects.nextConfigurationNumber());
        ProjectConfiguration project = projects.save(new ProjectConfiguration(id, c.name().trim(), c.siteName(),
                c.siteAddress(), design.reference().designId(), design.reference().publicationReference(),
                design.reference().name(), currentUser()));
        project.stateWall(c.wallPurpose(), c.wallType());
        for (PublishedDesignApi.LayoutView l : design.layouts()) {
            layouts.save(new ProjectLayout(id, l.layoutId(), l.label(), l.widthMm(), l.heightMm()));
            for (PublishedDesignApi.WallItemView i : l.wallItems()) {
                wallItems.save(new ProjectWallItem(id, i.wallItemId(), l.layoutId(), i.skuId(), i.xMm(), i.yMm(),
                        i.required(), i.notes()));
            }
            for (PublishedDesignApi.ZoneView z : l.zones()) {
                zones.save(new ProjectZone(id, l.layoutId(), z.zoneId(), z.label(), z.areaMm2(),
                        z.polygon().stream().map(p -> List.of(p[0], p[1])).toList()));
                for (PublishedDesignApi.PlacementView p : z.placements()) {
                    placements.save(new ProjectPlacement(id, p.placementId(), l.layoutId(), z.zoneId(), p.skuId(),
                            p.classification(), p.xMm(), p.yMm(), p.notes()));
                }
            }
        }
        if (c.copyReferenceBom()) {
            copyReferenceBomInto(project);
        }
        return project;
    }

    public ProjectConfiguration update(String id, ProjectCommands.UpdateProject c) {
        ProjectConfiguration p = preparing(id);
        if (c.name() == null || c.name().isBlank()) {
            throw ProjectProblem.rejected("PROJECT_INVALID", "Project name is required", List.of());
        }
        p.rename(c.name().trim(), c.siteName(), c.siteAddress());
        return p;
    }

    // ------------------------------------------------------------------ configuration

    /** States the customer's wall for a project created before this was asked. It must match the design. */
    public ProjectConfiguration stateWall(String id, ProjectCommands.StateWall c) {
        ProjectConfiguration p = preparing(id);
        requireSameWall(source(p), c.wallPurpose(), c.wallType());
        p.stateWall(c.wallPurpose(), c.wallType());
        return p;
    }

    /** The wall and its shape decide which design may be used (contract 2); the room never does. */
    private static void requireSameWall(PublishedDesignApi.PublishedDesign design, String wallPurpose, String wallType) {
        List<String> v = new ArrayList<>();
        if (wallPurpose == null || wallType == null) {
            v.add("State the purpose and shape of the customer's wall");
        } else {
            if (!wallPurpose.equals(design.reference().wallPurpose())) {
                v.add("The design is for wall purpose " + design.reference().wallPurpose() + ", not " + wallPurpose);
            }
            if (!wallType.equals(design.reference().wallType())) {
                v.add("The design is for wall shape " + design.reference().wallType() + ", not " + wallType);
            }
        }
        if (!v.isEmpty()) {
            throw ProjectProblem.rejected("DESIGN_DOES_NOT_FIT_WALL", "This design cannot be used for this wall", v);
        }
    }

    /**
     * Enters the customer's wall. The Layout and its rectangular Zones follow in the published proportion, width and height
     * each on their own, to a thousandth of a millimetre. Zone sizes entered earlier for this Layout are replaced.
     */
    public ProjectLayout enterWall(String id, long sourceLayoutId, ProjectCommands.EnterWall c) {
        ProjectConfiguration p = preparing(id);
        ProjectLayout layout = layout(id, sourceLayoutId);
        PublishedDesignApi.LayoutView drawn = drawn(p, sourceLayoutId);
        if (invalid(c.wallWidthMm()) || invalid(c.wallHeightMm())) {
            throw ProjectProblem.rejected("WALL_INVALID", "Wall width and height must be above 0, up to 100 000 mm", List.of());
        }
        BigDecimal designWidth = drawn.wall().widthMm();
        BigDecimal designHeight = drawn.wall().heightMm();
        layout.putOnWall(c.wallWidthMm(), c.wallHeightMm(), inProportion(drawn.widthMm(), c.wallWidthMm(), designWidth),
                inProportion(drawn.heightMm(), c.wallHeightMm(), designHeight));
        Map<Long, ProjectZone> own = zonesOf(id, sourceLayoutId);
        drawn.zones().stream().filter(z -> z.limits() != null).forEach(z -> own.get(z.zoneId()).resize(
                inProportion(BigDecimal.valueOf(z.drawnWidthMm()), c.wallWidthMm(), designWidth),
                inProportion(BigDecimal.valueOf(z.drawnHeightMm()), c.wallHeightMm(), designHeight)));
        p.furnitureChecked(false);
        return layout;
    }

    /** Stores the sizes as typed. Whether they fit is answered by the check; nothing is corrected or redistributed. */
    public void resizeZones(String id, long sourceLayoutId, ProjectCommands.ResizeZones c) {
        ProjectConfiguration p = preparing(id);
        if (layout(id, sourceLayoutId).getWallWidthMm() == null) {
            throw ProjectProblem.rejected("ZONES_INVALID", "Enter the customer's wall first", List.of());
        }
        Set<Long> expected = drawn(p, sourceLayoutId).zones().stream().filter(z -> z.limits() != null)
                .map(PublishedDesignApi.ZoneView::zoneId).collect(Collectors.toSet());
        List<String> v = new ArrayList<>();
        if (c.zones().size() != expected.size()
                || !expected.equals(c.zones().stream().map(ProjectCommands.ZoneSize::zoneId).collect(Collectors.toSet()))) {
            v.add("Give one size for each rectangular Zone of the Layout, and for no other Zone");
        }
        if (c.zones().stream().anyMatch(z -> invalid(z.widthMm()) || invalid(z.heightMm()))) {
            v.add("Zone width and height must be above 0, up to 100 000 mm");
        }
        if (!v.isEmpty()) {
            throw ProjectProblem.rejected("ZONES_INVALID", "The Zone sizes were not saved", v);
        }
        Map<Long, ProjectZone> own = zonesOf(id, sourceLayoutId);
        c.zones().forEach(z -> own.get(z.zoneId()).resize(z.widthMm(), z.heightMm()));
        p.furnitureChecked(false);
    }

    /** Chooses one of the colours the design offers for a wall panel. The Designer's placement is not changed. */
    public void chooseColour(String id, long placementId, ProjectCommands.ChooseColour c) {
        ProjectConfiguration p = preparing(id);
        ProjectPlacement placement = placements.findById(placementId)
                .filter(x -> x.getConfigurationDesignId().equals(id))
                .orElseThrow(() -> ProjectProblem.notFound("Placement " + placementId));
        if (c.skuId() == null || c.skuId().equals(placement.getSkuId())) {
            colours.findById(placementId).ifPresent(colours::delete);
        } else {
            boolean offered = drawn(p, placement.getSourceLayoutId()).zones().stream()
                    .flatMap(z -> z.placements().stream())
                    .filter(x -> x.placementId() == placement.getSourcePlacementId())
                    .anyMatch(x -> x.offeredColours().contains(c.skuId()));
            if (!offered) {
                throw ProjectProblem.rejected("COLOUR_NOT_OFFERED", "The design does not offer " + c.skuId()
                        + " for this wall panel", List.of());
            }
            colours.save(new ProjectColour(placementId, id, c.skuId()));
        }
        p.touch();
    }

    /** Leaves an optional item out, or takes it back. Nobody moves furniture in a project. */
    public void includeItem(String id, long wallItemId, ProjectCommands.IncludeItem c) {
        ProjectConfiguration p = preparing(id);
        ProjectWallItem item = wallItems.findByConfigurationDesignIdOrderById(id).stream()
                .filter(i -> i.getId() == wallItemId).findFirst()
                .orElseThrow(() -> ProjectProblem.notFound("Wall item " + wallItemId));
        if (item.isRequired() && !c.included()) {
            throw ProjectProblem.rejected("ITEM_REQUIRED", item.getSkuId() + " is required by the design and cannot be left out",
                    List.of());
        }
        item.include(c.included());
        p.furnitureChecked(false);
    }

    public ProjectConfiguration checkFurniture(String id, ProjectCommands.CheckFurniture c) {
        ProjectConfiguration p = preparing(id);
        p.furnitureChecked(c.checked());
        return p;
    }

    private PublishedDesignApi.PublishedDesign source(ProjectConfiguration p) {
        PublishedDesignApi.PublishedDesign d = sourceDesigns
                .publication(p.getSourceDesignId(), p.getSourcePublicationReference())
                .orElseThrow(() -> ProjectProblem.conflict("SOURCE_UNAVAILABLE",
                        "The content of the source publication is no longer available"));
        if (!d.reference().selectable()) {
            throw ProjectProblem.conflict("DESIGN_INCOMPLETE", "The source design does not state its walls and Zone limits. "
                    + "The Designer must complete a copy, and a new project must start from it");
        }
        return d;
    }

    private PublishedDesignApi.LayoutView drawn(ProjectConfiguration p, long sourceLayoutId) {
        return source(p).layouts().stream().filter(l -> l.layoutId() == sourceLayoutId).findFirst()
                .orElseThrow(() -> ProjectProblem.notFound("Layout " + sourceLayoutId));
    }

    private ProjectLayout layout(String id, long sourceLayoutId) {
        return layouts.findByConfigurationDesignIdOrderByLabel(id).stream()
                .filter(l -> l.getSourceLayoutId() == sourceLayoutId).findFirst()
                .orElseThrow(() -> ProjectProblem.notFound("Layout " + sourceLayoutId));
    }

    private Map<Long, ProjectZone> zonesOf(String id, long sourceLayoutId) {
        return zones.findByConfigurationDesignIdOrderBySourceLayoutIdAscLabelAsc(id).stream()
                .filter(z -> z.getSourceLayoutId() == sourceLayoutId)
                .collect(Collectors.toMap(ProjectZone::getSourceZoneId, Function.identity()));
    }

    private static BigDecimal inProportion(BigDecimal drawn, BigDecimal wall, BigDecimal drawnFor) {
        return drawn.multiply(wall).divide(drawnFor, 3, RoundingMode.HALF_UP);
    }

    private static boolean invalid(BigDecimal mm) {
        return mm == null || mm.signum() <= 0 || mm.compareTo(BigDecimal.valueOf(100_000)) > 0;
    }

    private Set<String> zoneKeys(String id) {
        Map<Long, String> layoutLabel = layouts.findByConfigurationDesignIdOrderByLabel(id).stream()
                .collect(Collectors.toMap(ProjectLayout::getSourceLayoutId, ProjectLayout::getLabel));
        return zones.findByConfigurationDesignIdOrderBySourceLayoutIdAscLabelAsc(id).stream()
                .map(z -> layoutLabel.get(z.getSourceLayoutId()) + "/" + z.getLabel())
                .collect(Collectors.toSet());
    }

    private List<ActualPlacementRules.Fact> placementFacts(String id) {
        Map<Long, String> layoutLabel = layouts.findByConfigurationDesignIdOrderByLabel(id).stream()
                .collect(Collectors.toMap(ProjectLayout::getSourceLayoutId, ProjectLayout::getLabel));
        Map<Long, String> zoneLabel = zones.findByConfigurationDesignIdOrderBySourceLayoutIdAscLabelAsc(id).stream()
                .collect(Collectors.toMap(ProjectZone::getSourceZoneId, ProjectZone::getLabel));
        List<ProjectPlacement> all = placements.findByConfigurationDesignIdOrderById(id);
        Map<Long, String> skus = check.skuByPlacement(id);
        Map<String, ProductSpecification> specs = products.getProducts(new HashSet<>(skus.values()));
        return all.stream()
                .map(pl -> new ActualPlacementRules.Fact(layoutLabel.get(pl.getSourceLayoutId()),
                        zoneLabel.get(pl.getSourceZoneId()),
                        skus.get(pl.getId()), pl.getClassification(),
                        specs.containsKey(skus.get(pl.getId())) ? specs.get(skus.get(pl.getId())).primaryRole() : null))
                .toList();
    }

    public SiteAdaptation addAdaptation(String id, ProjectCommands.AddAdaptation c) {
        ProjectConfiguration p = preparing(id);
        if (c.category() == null || c.description() == null || c.description().isBlank()) {
            throw ProjectProblem.rejected("ADAPTATION_INVALID", "Category and description are required", List.of());
        }
        if (c.sourceLayoutId() != null && layouts.findByConfigurationDesignIdOrderByLabel(id).stream()
                .noneMatch(l -> l.getSourceLayoutId().equals(c.sourceLayoutId()))) {
            throw ProjectProblem.rejected("ADAPTATION_INVALID", "Layout is not part of this project", List.of());
        }
        p.touch();
        return adaptations.save(new SiteAdaptation(id, c.sourceLayoutId(), c.category(), c.description().trim()));
    }

    public void removeAdaptation(String id, long adaptationId) {
        ProjectConfiguration p = preparing(id);
        SiteAdaptation a = adaptations.findById(adaptationId).filter(x -> x.getConfigurationDesignId().equals(id))
                .orElseThrow(() -> ProjectProblem.notFound("Adaptation " + adaptationId));
        adaptations.delete(a);
        p.touch();
    }

    // ------------------------------------------------------------------ Actual BOM

    /** Copies the source Reference BOM lines into the Actual BOM as explicit starting quantities (PREPARE). */
    public List<ActualBomLine> copyReferenceBom(String id) {
        ProjectConfiguration p = preparing(id);
        return copyReferenceBomInto(p);
    }

    private List<ActualBomLine> copyReferenceBomInto(ProjectConfiguration p) {
        List<ReferenceBomApi.ReferenceBomLineView> ref = sourceDesigns
                .referenceBom(p.getSourceDesignId(), p.getSourcePublicationReference())
                .orElseThrow(() -> ProjectProblem.conflict("SOURCE_UNAVAILABLE",
                        "The content of the source publication is no longer available; its Reference BOM cannot be read"));
        bomLines.deleteAllForProject(p.getConfigurationDesignId());
        p.touch();
        return bomLines.saveAll(ref.stream().map(l -> new ActualBomLine(p.getConfigurationDesignId(), l.lineNo(),
                l.layoutId(), l.zoneId(), l.skuId(), l.classification(), l.quantity(), l.unit(),
                l.primaryAnchorLineNo(), l.notes())).toList());
    }

    @Transactional(readOnly = true)
    public BomCalculationResult previewActualBom(String id, List<ProjectCommands.ActualBomLineCommand> lines) {
        ProjectConfiguration p = get(id);
        rejectMalformed(lines);
        List<String> structural = new ArrayList<>();
        List<ActualBomValidation.LineInput> inputs = toInputs(p, lines, structural);
        Map<String, ProductSpecification> specs = products.getProducts(lines.stream()
                .map(ProjectCommands.ActualBomLineCommand::skuId).filter(Objects::nonNull).collect(Collectors.toSet()));
        BomCalculationResult result = bomValidation.calculate("Actual BOM " + id, inputs, specs);
        List<BomCalculationResult.Violation> all = new ArrayList<>(result.violations());
        structural.forEach(m -> all.add(new BomCalculationResult.Violation("STRUCTURE", BomCalculationResult.Level.LINE,
                null, null, m)));
        for (ProjectCommands.ActualBomLineCommand l : lines) {
            ProductSpecification spec = specs.get(l.skuId());
            if (spec == null) {
                all.add(new BomCalculationResult.Violation("SKU_REFERENCE", BomCalculationResult.Level.LINE, null,
                        String.valueOf(l.lineNo()), "SKU " + l.skuId() + " does not exist in Product Truth"));
            } else if (!spec.active()) {
                all.add(new BomCalculationResult.Violation("SKU_REFERENCE", BomCalculationResult.Level.LINE, null,
                        String.valueOf(l.lineNo()), "SKU " + l.skuId() + " is " + spec.status()));
            }
        }
        return new BomCalculationResult(result.bomLabel(), result.totals(), all);
    }

    /**
     * Rejects request lines that cannot be interpreted at all (D-01, D-02): a null line element or a classification
     * that is not one of PRIMARY, OPTION, ADD_ON. Answered with a 422 problem in the project module's own format
     * before any conversion, instead of an unhandled server error. A missing classification stays permitted here;
     * whether it is allowed for the SKU is decided by the existing Actual BOM validation.
     */
    private static void rejectMalformed(List<ProjectCommands.ActualBomLineCommand> lines) {
        List<String> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            ProjectCommands.ActualBomLineCommand l = lines.get(i);
            if (l == null) {
                problems.add("Entry " + (i + 1) + " of the lines list is empty");
            } else if (!ActualBomValidation.isKnownClassification(l.classification())) {
                problems.add("Line " + l.lineNo() + ": classification '" + l.classification()
                        + "' is not one of " + ActualBomValidation.KNOWN_CLASSIFICATIONS);
            }
        }
        if (!problems.isEmpty()) {
            throw ProjectProblem.rejected("ACTUAL_BOM_INVALID", "The Actual BOM request is malformed", problems);
        }
    }

    /** PREPARE: the Consultant adjusts the Actual BOM. Invalid combinations are rejected here (BR-102, AC-44). */
    public List<ActualBomLine> saveActualBom(String id, List<ProjectCommands.ActualBomLineCommand> lines) {
        ProjectConfiguration p = preparing(id);
        BomCalculationResult result = previewActualBom(id, lines);
        if (!result.valid()) {
            throw ProjectProblem.rejected("ACTUAL_BOM_INVALID", "The Actual BOM was not saved",
                    ActualBomValidation.describe(result));
        }
        bomLines.deleteAllForProject(id);
        p.touch();
        return bomLines.saveAll(lines.stream().map(l -> new ActualBomLine(id, l.lineNo(), l.sourceLayoutId(),
                l.sourceZoneId(), l.skuId(), l.classification(), l.quantity(), l.unit(), l.primaryAnchorLineNo(),
                l.notes())).toList());
    }

    /** VALIDATE. */
    public ProjectConfiguration validate(String id) {
        ProjectConfiguration p = getForUpdate(id);
        requireState(p, ActualBomState.PREPARED, "validate");
        requireValid(p, "ACTUAL_BOM_INVALID", "Validation failed");
        p.markValidated();
        return p;
    }

    /** APPROVE — re-validated at approval (BR-102). */
    public ProjectConfiguration approve(String id) {
        ProjectConfiguration p = getForUpdate(id);
        requireState(p, ActualBomState.VALIDATED, "approve");
        requireValid(p, "ACTUAL_BOM_INVALID", "Approval refused: the Actual BOM is not valid");
        p.approve(currentUser());
        return p;
    }

    /**
     * PROTECT — the protection decision belongs to Project Truth (BR-56). It follows the customer's acceptance of the
     * quotation and a verified payment (decision 2), which the person protecting confirms. The product details of the TPS are
     * fixed here.
     */
    public ProjectConfiguration protect(String id, ProjectCommands.ProtectBom c) {
        ProjectConfiguration p = getForUpdate(id);
        requireState(p, ActualBomState.APPROVED, "protect");
        List<String> v = new ArrayList<>();
        if (c == null || !c.quotationAccepted()) {
            v.add("Confirm that the customer accepted the quotation");
        }
        if (c == null || !c.paymentVerified()) {
            v.add("Confirm that the payment was verified");
        }
        if (c == null || c.approvalReference() == null || c.approvalReference().isBlank()) {
            v.add("Enter the approval reference stated in the accepted quotation");
        } else if (!c.approvalReference().trim().equals(p.getApprovalReference())) {
            v.add("The quotation was made from " + c.approvalReference().trim() + ", but the current approval is "
                    + p.getApprovalReference() + "; that quotation is cancelled");
        }
        if (!v.isEmpty()) {
            throw ProjectProblem.rejected("CONFIRMATION_REQUIRED", "The Actual BOM was not protected", v);
        }
        Used used = used(id);
        Map<String, ProductSpecification> specs = products.getProducts(used.skuIds());
        if (!specs.keySet().containsAll(used.skuIds())) {
            throw ProjectProblem.conflict("PRODUCT_UNAVAILABLE", "The details of a product in this project cannot be read");
        }
        protectedProducts.saveAll(used.skuIds().stream().sorted().map(sku -> new ProtectedProduct(id, specs.get(sku)))
                .toList());
        p.protect(currentUser());
        return p;
    }

    public ProjectConfiguration reopen(String id) {
        ProjectConfiguration p = getForUpdate(id);
        if (p.getActualBomState() == ActualBomState.PROTECTED) {
            // Post-protection revision is not defined (Q-17); a protected Actual BOM stays immutable.
            throw ProjectProblem.conflict("ACTUAL_BOM_PROTECTED", "A protected Actual BOM cannot be reopened (Q-17)");
        }
        if (p.getActualBomState() == ActualBomState.PREPARED) {
            return p;
        }
        p.reopen();
        return p;
    }

    @Transactional(readOnly = true)
    public BomCalculationResult.VarianceReport variance(String id) {
        ProjectConfiguration p = get(id);
        List<ReferenceBomApi.ReferenceBomLineView> ref = sourceDesigns
                .referenceBom(p.getSourceDesignId(), p.getSourcePublicationReference())
                .orElseThrow(() -> ProjectProblem.conflict("SOURCE_UNAVAILABLE",
                        "The content of the source publication is no longer available; variance cannot be reported"));
        List<ActualBomLine> actual = bomLines.findByConfigurationDesignIdOrderByLineNo(id);
        Set<String> skuIds = new HashSet<>();
        ref.forEach(l -> skuIds.add(l.skuId()));
        actual.forEach(l -> skuIds.add(l.getSkuId()));
        Map<String, ProductSpecification> specs = products.getProducts(skuIds);
        List<ActualBomValidation.LineInput> refInputs = ref.stream().map(l -> new ActualBomValidation.LineInput(
                l.lineNo(), null, null, l.skuId(), l.classification(), l.quantity(), l.unit(), l.primaryAnchorLineNo()))
                .toList();
        List<ActualBomValidation.LineInput> actInputs = actual.stream().map(l -> new ActualBomValidation.LineInput(
                l.getLineNo(), null, null, l.getSkuId(), l.getClassification(), l.getQuantity(), l.getUnit(),
                l.getPrimaryAnchorLineNo())).toList();
        return bomValidation.compare(refInputs, actInputs, specs);
    }

    // ------------------------------------------------------------------ quotation list

    /** The product list for the quotation, for an approved Actual BOM only (contract 5). It is printed, never stored. */
    @Transactional(readOnly = true)
    public byte[] quotationList(String id) {
        ProjectConfiguration p = get(id);
        if (p.getApprovalReference() == null) {
            throw ProjectProblem.conflict("NOT_APPROVED", p.getActualBomState() == ActualBomState.PROTECTED
                    ? "This project was protected before approvals had a reference, so it has no quotation list"
                    : "Only an approved Actual BOM has a quotation list (current state: " + p.getActualBomState() + ")");
        }
        List<ActualBomLine> lines = bomLines.findByConfigurationDesignIdOrderByLineNo(id);
        Map<String, ProductSpecification> specs = products.getProducts(lines.stream().map(ActualBomLine::getSkuId)
                .collect(Collectors.toSet()));
        Map<String, String> names = new HashMap<>();
        specs.forEach((sku, s) -> names.put(sku, s.name()));
        protectedProducts.findByConfigurationDesignId(id).forEach(s -> names.put(s.getSkuId(), s.getName()));
        BomCalculationResult result = bomValidation.calculate("Quotation list " + id, lines.stream()
                .map(l -> new ActualBomValidation.LineInput(l.getLineNo(), null, null, l.getSkuId(), l.getClassification(),
                        l.getQuantity(), l.getUnit(), l.getPrimaryAnchorLineNo())).toList(), specs);
        return pdf.render(QuotationList.document(p, result.totals(), names));
    }

    // ------------------------------------------------------------------ TPS

    /** Products, placements and items that the TPS of a project prints. */
    private record Used(List<ActualBomLine> lines, List<ProjectPlacement> placements, List<ProjectWallItem> items,
                        Map<Long, String> skus, Set<String> skuIds) {
    }

    private Used used(String id) {
        List<ActualBomLine> lines = bomLines.findByConfigurationDesignIdOrderByLineNo(id);
        List<ProjectWallItem> items = wallItems.findByConfigurationDesignIdOrderById(id).stream()
                .filter(ProjectWallItem::isIncluded).toList();
        Map<Long, String> skus = check.skuByPlacement(id);
        Set<String> skuIds = Stream.of(lines.stream().map(ActualBomLine::getSkuId), skus.values().stream(),
                items.stream().map(ProjectWallItem::getSkuId)).flatMap(Function.identity()).collect(Collectors.toSet());
        return new Used(lines, placements.findByConfigurationDesignIdOrderById(id), items, skus, skuIds);
    }

    /**
     * Submits a protected TPS Generation Request (Project → TPS). The project module verifies protection first
     * (BR-60): TPS cannot be invoked through the Project workflow before protection (AC-04).
     */
    public TpsDocumentReference generateTps(String id) {
        ProjectConfiguration p = get(id);
        if (p.getActualBomState() != ActualBomState.PROTECTED || p.getProtectionReference() == null) {
            throw ProjectProblem.conflict("TPS_NOT_ELIGIBLE",
                    "Only a protected Actual BOM is eligible for TPS generation (current state: " + p.getActualBomState() + ")");
        }
        Used used = used(id);
        Map<String, ProtectedProduct> fixed = protectedProducts.findByConfigurationDesignId(id).stream()
                .collect(Collectors.toMap(ProtectedProduct::getSkuId, Function.identity()));
        boolean fixedAtProtection = !fixed.isEmpty();
        if (!fixedAtProtection) {
            // Protected before step 5: nothing was fixed then, so the present details are printed and the TPS says so.
            products.getProducts(used.skuIds()).forEach((sku, spec) -> fixed.put(sku, new ProtectedProduct(id, spec)));
        }
        Map<Long, PublishedDesignApi.WallView> publishedWalls = new HashMap<>();
        sourceDesigns.publication(p.getSourceDesignId(), p.getSourcePublicationReference())
                .ifPresent(d -> d.layouts().forEach(l -> publishedWalls.put(l.layoutId(), l.wall())));
        var request = TpsRequestFactory.build(p, layouts.findByConfigurationDesignIdOrderByLabel(id), publishedWalls,
                zones.findByConfigurationDesignIdOrderBySourceLayoutIdAscLabelAsc(id), used.placements(), used.skus(),
                used.items(), adaptations.findByConfigurationDesignIdOrderById(id), used.lines(), fixed, fixedAtProtection);
        TpsDocumentReference reference = tps.generate(request);
        tpsDocuments.save(new ProjectTpsDocument(reference.documentId(), id, p.getProtectionReference(), currentUser()));
        return reference;
    }

    // ------------------------------------------------------------------ helpers

    private void requireValid(ProjectConfiguration p, String code, String message) {
        List<ProjectCommands.ActualBomLineCommand> commands = bomLines
                .findByConfigurationDesignIdOrderByLineNo(p.getConfigurationDesignId()).stream()
                .map(l -> new ProjectCommands.ActualBomLineCommand(l.getLineNo(), l.getSourceLayoutId(),
                        l.getSourceZoneId(), l.getSkuId(), l.getClassification(), l.getQuantity(), l.getUnit(),
                        l.getPrimaryAnchorLineNo(), l.getNotes()))
                .toList();
        List<String> v = new ArrayList<>();
        if (commands.isEmpty()) {
            v.add("The Actual BOM is empty");
        }
        v.addAll(ActualBomValidation.describe(previewActualBom(p.getConfigurationDesignId(), commands)));
        v.addAll(ActualPlacementRules.check(placementFacts(p.getConfigurationDesignId()),
                zoneKeys(p.getConfigurationDesignId())));
        check.check(p).forEach(f -> v.add(f.message()));
        Map<Long, String> skus = check.skuByPlacement(p.getConfigurationDesignId());
        Map<String, ProductSpecification> specs = products.getProducts(new HashSet<>(skus.values()));
        placements.findByConfigurationDesignIdOrderById(p.getConfigurationDesignId()).forEach(pl -> {
            String sku = skus.get(pl.getId());
            ProductSpecification s = specs.get(sku);
            if (s == null || !s.active()) {
                v.add("Placement SKU " + sku + " is not an active product");
            } else if ("PRIMARY".equals(pl.getClassification()) && s.primaryRole() == null) {
                v.add("Placement SKU " + sku + " has no Product Role; Admin must assign one");
            }
        });
        List<ProjectWallItem> items = wallItems.findByConfigurationDesignIdOrderById(p.getConfigurationDesignId())
                .stream().filter(ProjectWallItem::isIncluded).toList();
        Map<String, ProductSpecification> itemSpecs = products.getProducts(items.stream().map(ProjectWallItem::getSkuId)
                .collect(Collectors.toSet()));
        items.stream().map(ProjectWallItem::getSkuId).distinct()
                .filter(sku -> !itemSpecs.containsKey(sku) || !itemSpecs.get(sku).active())
                .forEach(sku -> v.add("Wall item SKU " + sku + " is not an active product"));
        if (!v.isEmpty()) {
            throw ProjectProblem.rejected(code, message, v);
        }
    }

    private List<ActualBomValidation.LineInput> toInputs(ProjectConfiguration p,
                                                         List<ProjectCommands.ActualBomLineCommand> lines,
                                                         List<String> problems) {
        String id = p.getConfigurationDesignId();
        Map<Long, ProjectLayout> layoutById = layouts.findByConfigurationDesignIdOrderByLabel(id).stream()
                .collect(Collectors.toMap(ProjectLayout::getSourceLayoutId, Function.identity()));
        Map<Long, ProjectZone> zoneById = zones.findByConfigurationDesignIdOrderBySourceLayoutIdAscLabelAsc(id).stream()
                .collect(Collectors.toMap(ProjectZone::getSourceZoneId, Function.identity()));
        Set<Integer> numbers = new HashSet<>();
        List<ActualBomValidation.LineInput> out = new ArrayList<>();
        for (ProjectCommands.ActualBomLineCommand l : lines) {
            if (l.lineNo() <= 0 || !numbers.add(l.lineNo())) {
                problems.add("Line number " + l.lineNo() + " must be positive and unique");
            }
            Long layoutId = l.sourceLayoutId();
            String zoneLabel = null;
            if (l.sourceZoneId() != null) {
                ProjectZone z = zoneById.get(l.sourceZoneId());
                if (z == null) {
                    problems.add("Line " + l.lineNo() + ": Zone " + l.sourceZoneId() + " is not part of this project");
                } else {
                    zoneLabel = z.getLabel();
                    if (layoutId != null && !layoutId.equals(z.getSourceLayoutId())) {
                        problems.add("Line " + l.lineNo() + ": Zone does not belong to the given Layout");
                    }
                    layoutId = z.getSourceLayoutId();
                }
            }
            String layoutLabel = null;
            if (layoutId != null) {
                ProjectLayout layout = layoutById.get(layoutId);
                if (layout == null) {
                    problems.add("Line " + l.lineNo() + ": Layout " + layoutId + " is not part of this project");
                } else {
                    layoutLabel = layout.getLabel();
                }
            }
            out.add(new ActualBomValidation.LineInput(l.lineNo(), layoutLabel, zoneLabel, l.skuId(), l.classification(),
                    l.quantity(), l.unit(), l.primaryAnchorLineNo()));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public ProjectConfiguration get(String id) {
        return projects.findById(id).filter(ProjectAccess::accessible)
                .orElseThrow(() -> ProjectProblem.notFound("Project " + id));
    }

    /**
     * Loads the project with its row lock held to the end of the transaction (R-01). Used by every lifecycle
     * transition and, through {@link #preparing}, by every edit, so that the state check and the write it guards are atomic with
     * respect to other transitions on the same project: a save that saw PREPARED completes before a concurrent
     * validate/approve/protect reads the project, and a save that arrives after protection sees PROTECTED.
     */
    private ProjectConfiguration getForUpdate(String id) {
        return projects.findByIdForUpdate(id).filter(ProjectAccess::accessible)
                .orElseThrow(() -> ProjectProblem.notFound("Project " + id));
    }

    private ProjectConfiguration preparing(String id) {
        ProjectConfiguration p = getForUpdate(id);
        if (!p.getActualBomState().editable()) {
            throw ProjectProblem.conflict("PROJECT_LOCKED", "The project is " + p.getActualBomState()
                    + "; " + (p.getActualBomState() == ActualBomState.PROTECTED
                    ? "a protected project cannot be changed (Q-17)" : "reopen it to make changes"));
        }
        return p;
    }

    private static void requireState(ProjectConfiguration p, ActualBomState expected, String action) {
        if (p.getActualBomState() != expected) {
            throw ProjectProblem.conflict("INVALID_TRANSITION", "Cannot " + action + " an Actual BOM in state "
                    + p.getActualBomState() + " (requires " + expected + ")");
        }
    }

    private static String currentUser() {
        return ProjectAccess.currentUser();
    }
}
