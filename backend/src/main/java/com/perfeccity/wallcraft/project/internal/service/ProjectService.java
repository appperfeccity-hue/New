package com.perfeccity.wallcraft.project.internal.service;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult;
import com.perfeccity.wallcraft.design.api.PublishedDesignApi;
import com.perfeccity.wallcraft.design.api.ReferenceBomApi;
import com.perfeccity.wallcraft.product.api.ProductQueryApi;
import com.perfeccity.wallcraft.product.api.ProductSpecification;
import com.perfeccity.wallcraft.project.internal.actualbom.ActualBomLine;
import com.perfeccity.wallcraft.project.internal.actualbom.ActualBomValidation;
import com.perfeccity.wallcraft.project.internal.adaptations.SiteAdaptation;
import com.perfeccity.wallcraft.project.internal.configuration.ProjectConfiguration;
import com.perfeccity.wallcraft.project.internal.dimensions.ProjectLayout;
import com.perfeccity.wallcraft.project.internal.finishes.VariantSelectionPolicy;
import com.perfeccity.wallcraft.project.internal.lifecycle.ActualBomState;
import com.perfeccity.wallcraft.project.internal.persistence.ActualBomLineRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectConfigurationRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectLayoutRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectPlacementRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectTpsDocumentRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectZoneRepository;
import com.perfeccity.wallcraft.project.internal.persistence.SiteAdaptationRepository;
import com.perfeccity.wallcraft.project.internal.placement.ActualPlacementRules;
import com.perfeccity.wallcraft.project.internal.placement.ProjectPlacement;
import com.perfeccity.wallcraft.project.internal.source.ProjectZone;
import com.perfeccity.wallcraft.project.internal.source.SourceDesignResolver;
import com.perfeccity.wallcraft.project.internal.tpsassociation.ProjectTpsDocument;
import com.perfeccity.wallcraft.project.internal.tpsassociation.TpsRequestFactory;
import com.perfeccity.wallcraft.tps.api.TpsDocumentReference;
import com.perfeccity.wallcraft.tps.api.TpsGenerationApi;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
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
    private final SiteAdaptationRepository adaptations;
    private final ActualBomLineRepository bomLines;
    private final ProjectTpsDocumentRepository tpsDocuments;
    private final SourceDesignResolver sourceDesigns;
    private final ProductQueryApi products;
    private final ActualBomValidation bomValidation;
    private final TpsGenerationApi tps;

    public ProjectService(ProjectConfigurationRepository projects, ProjectLayoutRepository layouts,
                          ProjectZoneRepository zones, ProjectPlacementRepository placements,
                          SiteAdaptationRepository adaptations, ActualBomLineRepository bomLines,
                          ProjectTpsDocumentRepository tpsDocuments, SourceDesignResolver sourceDesigns,
                          ProductQueryApi products, ActualBomValidation bomValidation, TpsGenerationApi tps) {
        this.projects = projects;
        this.layouts = layouts;
        this.zones = zones;
        this.placements = placements;
        this.adaptations = adaptations;
        this.bomLines = bomLines;
        this.tpsDocuments = tpsDocuments;
        this.sourceDesigns = sourceDesigns;
        this.products = products;
        this.bomValidation = bomValidation;
        this.tps = tps;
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
        String id = String.format("PRJ-%05d", projects.nextConfigurationNumber());
        ProjectConfiguration project = projects.save(new ProjectConfiguration(id, c.name().trim(), c.siteName(),
                c.siteAddress(), design.reference().designId(), design.reference().publicationReference(),
                design.reference().name(), currentUser()));
        for (PublishedDesignApi.LayoutView l : design.layouts()) {
            layouts.save(new ProjectLayout(id, l.layoutId(), l.label(), l.widthMm(), l.heightMm()));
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

    public ProjectLayout setDimensions(String id, long sourceLayoutId, ProjectCommands.ActualDimensions c) {
        ProjectConfiguration p = preparing(id);
        ProjectLayout layout = layouts.findByConfigurationDesignIdOrderByLabel(id).stream()
                .filter(l -> l.getSourceLayoutId() == sourceLayoutId).findFirst()
                .orElseThrow(() -> ProjectProblem.notFound("Layout " + sourceLayoutId));
        if (c.actualWidthMm() == null || c.actualHeightMm() == null || c.actualWidthMm().signum() <= 0
                || c.actualHeightMm().signum() <= 0 || c.actualWidthMm().compareTo(BigDecimal.valueOf(100_000)) > 0
                || c.actualHeightMm().compareTo(BigDecimal.valueOf(100_000)) > 0) {
            throw ProjectProblem.rejected("DIMENSIONS_INVALID", "Actual dimensions must be between 0 and 100 000 mm", List.of());
        }
        layout.setActualDimensions(c.actualWidthMm(), c.actualHeightMm());
        p.touch();
        return layout;
    }

    public ProjectPlacement configurePlacement(String id, long placementId, ProjectCommands.ConfigurePlacement c) {
        ProjectConfiguration p = preparing(id);
        ProjectPlacement placement = placements.findById(placementId)
                .filter(pl -> pl.getConfigurationDesignId().equals(id))
                .orElseThrow(() -> ProjectProblem.notFound("Placement " + placementId));
        Map<String, ProductSpecification> specs = products.getProducts(
                Stream.of(placement.getDesignSkuId(), c.skuId()).filter(Objects::nonNull).toList());
        List<String> v = new ArrayList<>(VariantSelectionPolicy.check(specs.get(placement.getDesignSkuId()),
                specs.get(c.skuId()), placement.getClassification()));
        // BR-30 / BR-52: the position stays inside the source Zone; topology is never changed by the Consultant.
        ProjectZone zone = zones.findByConfigurationDesignIdOrderBySourceLayoutIdAscLabelAsc(id).stream()
                .filter(z -> z.getSourceZoneId().equals(placement.getSourceZoneId())).findFirst().orElse(null);
        if (zone == null || !ActualPlacementRules.insideZone(zone.getPolygon(), c.xMm(), c.yMm())) {
            v.add("Placement position must lie inside its source Zone"
                    + (zone == null ? "" : " " + zone.getLabel()) + " (BR-30, BR-52)");
        }
        if (v.isEmpty()) {
            // Validation level C (OD-Q33): published structural rules are preserved.
            List<ActualPlacementRules.Fact> facts = placementFacts(id, placement.getId(), c.skuId());
            v.addAll(ActualPlacementRules.check(facts, zoneKeys(id)));
        }
        if (!v.isEmpty()) {
            throw ProjectProblem.rejected("PLACEMENT_INVALID", "The actual placement is not permitted", v);
        }
        placement.configure(c.skuId(), c.xMm(), c.yMm(), c.notes());
        p.touch();
        return placement;
    }

    private Set<String> zoneKeys(String id) {
        Map<Long, String> layoutLabel = layouts.findByConfigurationDesignIdOrderByLabel(id).stream()
                .collect(Collectors.toMap(ProjectLayout::getSourceLayoutId, ProjectLayout::getLabel));
        return zones.findByConfigurationDesignIdOrderBySourceLayoutIdAscLabelAsc(id).stream()
                .map(z -> layoutLabel.get(z.getSourceLayoutId()) + "/" + z.getLabel())
                .collect(Collectors.toSet());
    }

    private List<ActualPlacementRules.Fact> placementFacts(String id, Long overrideId, String overrideSku) {
        Map<Long, String> layoutLabel = layouts.findByConfigurationDesignIdOrderByLabel(id).stream()
                .collect(Collectors.toMap(ProjectLayout::getSourceLayoutId, ProjectLayout::getLabel));
        Map<Long, String> zoneLabel = zones.findByConfigurationDesignIdOrderBySourceLayoutIdAscLabelAsc(id).stream()
                .collect(Collectors.toMap(ProjectZone::getSourceZoneId, ProjectZone::getLabel));
        return placements.findByConfigurationDesignIdOrderById(id).stream()
                .map(pl -> new ActualPlacementRules.Fact(layoutLabel.get(pl.getSourceLayoutId()),
                        zoneLabel.get(pl.getSourceZoneId()),
                        pl.getId().equals(overrideId) ? overrideSku : pl.getSkuId(), pl.getClassification()))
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
                        "The source publication is no longer published; its Reference BOM cannot be read"));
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

    /** PROTECT — the protection decision belongs to Project Truth (BR-56). */
    public ProjectConfiguration protect(String id) {
        ProjectConfiguration p = getForUpdate(id);
        requireState(p, ActualBomState.APPROVED, "protect");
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
                        "The source publication is no longer published; variance cannot be reported"));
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

    // ------------------------------------------------------------------ TPS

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
        List<ActualBomLine> lines = bomLines.findByConfigurationDesignIdOrderByLineNo(id);
        List<ProjectPlacement> projectPlacements = placements.findByConfigurationDesignIdOrderById(id);
        Set<String> skuIds = Stream.concat(lines.stream().map(ActualBomLine::getSkuId),
                projectPlacements.stream().map(ProjectPlacement::getSkuId)).collect(Collectors.toSet());
        var request = TpsRequestFactory.build(p, layouts.findByConfigurationDesignIdOrderByLabel(id),
                zones.findByConfigurationDesignIdOrderBySourceLayoutIdAscLabelAsc(id), projectPlacements,
                adaptations.findByConfigurationDesignIdOrderById(id), lines, products.getProducts(skuIds));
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
        v.addAll(ActualPlacementRules.check(placementFacts(p.getConfigurationDesignId(), null, null),
                zoneKeys(p.getConfigurationDesignId())));
        Map<String, ProductSpecification> specs = products.getProducts(placements
                .findByConfigurationDesignIdOrderById(p.getConfigurationDesignId()).stream()
                .map(ProjectPlacement::getSkuId).collect(Collectors.toSet()));
        placements.findByConfigurationDesignIdOrderById(p.getConfigurationDesignId()).forEach(pl -> {
            ProductSpecification s = specs.get(pl.getSkuId());
            if (s == null || !s.active()) {
                v.add("Placement SKU " + pl.getSkuId() + " is not an active product");
            }
        });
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
        return projects.findById(id).orElseThrow(() -> ProjectProblem.notFound("Project " + id));
    }

    /**
     * Loads the project with its row lock held to the end of the transaction (R-01). Used by every lifecycle
     * transition and, through {@link #preparing}, by every edit, so that the state check and the write it guards are atomic with
     * respect to other transitions on the same project: a save that saw PREPARED completes before a concurrent
     * validate/approve/protect reads the project, and a save that arrives after protection sees PROTECTED.
     */
    private ProjectConfiguration getForUpdate(String id) {
        return projects.findByIdForUpdate(id).orElseThrow(() -> ProjectProblem.notFound("Project " + id));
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
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? null : auth.getName();
    }
}
