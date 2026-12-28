package com.perfeccity.wallcraft.project.internal.tpsassociation;

import com.perfeccity.wallcraft.design.api.PublishedDesignApi;
import com.perfeccity.wallcraft.project.internal.actualbom.ActualBomLine;
import com.perfeccity.wallcraft.project.internal.adaptations.SiteAdaptation;
import com.perfeccity.wallcraft.project.internal.configuration.ProjectConfiguration;
import com.perfeccity.wallcraft.project.internal.dimensions.ProjectLayout;
import com.perfeccity.wallcraft.project.internal.placement.ProjectPlacement;
import com.perfeccity.wallcraft.project.internal.placement.ProjectWallItem;
import com.perfeccity.wallcraft.project.internal.source.ProjectZone;
import com.perfeccity.wallcraft.tps.api.TpsGenerationRequest;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Builds the immutable TPS Generation Request from protected Project Truth (S2 §8.3). Called only after the project
 * module verified that the Actual BOM is protected (BR-60). Carries no commercial information (BR-63).
 */
public final class TpsRequestFactory {

    private static final String ON_WALL = "On wall";
    private static final String ON_WALL_POSITION = "Position: item's bottom-left corner from the wall's bottom-left corner.";

    private TpsRequestFactory() {
    }

    public static TpsGenerationRequest build(ProjectConfiguration p, List<ProjectLayout> layouts,
                                             Map<Long, PublishedDesignApi.WallView> publishedWalls, List<ProjectZone> zones,
                                             List<ProjectPlacement> placements, Map<Long, String> skus,
                                             List<ProjectWallItem> wallItems,
                                             List<SiteAdaptation> adaptations,
                                             List<ActualBomLine> lines, Map<String, ProtectedProduct> specs,
                                             boolean productsFixedAtProtection) {
        Map<Long, String> layoutLabel = layouts.stream()
                .collect(Collectors.toMap(ProjectLayout::getSourceLayoutId, ProjectLayout::getLabel));
        Map<Long, String> zoneLabel = zones.stream()
                .collect(Collectors.toMap(ProjectZone::getSourceZoneId, ProjectZone::getLabel));

        List<TpsGenerationRequest.LayoutSpec> layoutSpecs = layouts.stream().map(l -> new TpsGenerationRequest.LayoutSpec(
                l.getLabel(), l.getDesignWidthMm(), l.getDesignHeightMm(), l.getActualWidthMm(), l.getActualHeightMm(),
                wall(l, publishedWalls.get(l.getSourceLayoutId())),
                zones.stream().filter(z -> z.getSourceLayoutId().equals(l.getSourceLayoutId()))
                        .map(z -> new TpsGenerationRequest.ZoneSpec(z.getLabel(), z.getAreaMm2(),
                                z.getPolygon().stream().map(pt -> new double[]{pt.get(0), pt.get(1)}).toList(),
                                z.getWidthMm(), z.getHeightMm()))
                        .toList())).toList();

        Stream<TpsGenerationRequest.PlacementSpec> inZones = placements.stream().map(pl -> {
            // The colour chosen for this project, or the designed one.
            String sku = skus.get(pl.getId());
            ProtectedProduct s = specs.get(sku);
            return new TpsGenerationRequest.PlacementSpec(layoutLabel.get(pl.getSourceLayoutId()),
                    zoneLabel.get(pl.getSourceZoneId()), sku, s == null ? null : s.getName(),
                    pl.getClassification(), s == null ? null : finish(s), pl.getXMm(), pl.getYMm(), pl.getNotes());
        });
        // Furniture and decor lights belong to the wall, not to a Zone (BR-30).
        Stream<TpsGenerationRequest.PlacementSpec> onWall = wallItems.stream().map(i -> {
            ProtectedProduct s = specs.get(i.getSkuId());
            return new TpsGenerationRequest.PlacementSpec(layoutLabel.get(i.getSourceLayoutId()), ON_WALL, i.getSkuId(),
                    s == null ? null : s.getName(), "ADD_ON", s == null ? null : finish(s), i.getXMm(), i.getYMm(),
                    ON_WALL_POSITION + (i.getNotes() == null || i.getNotes().isBlank() ? "" : " " + i.getNotes()));
        });
        List<TpsGenerationRequest.PlacementSpec> placementSpecs = Stream.concat(inZones, onWall).toList();

        List<TpsGenerationRequest.BomLineSpec> bom = lines.stream().map(l -> {
            ProtectedProduct s = specs.get(l.getSkuId());
            return new TpsGenerationRequest.BomLineSpec(l.getLineNo(), l.getSkuId(), s == null ? null : s.getName(),
                    l.getClassification(), l.getQuantity(), l.getUnit(), l.getPrimaryAnchorLineNo(),
                    l.getSourceLayoutId() == null ? null : layoutLabel.get(l.getSourceLayoutId()),
                    l.getSourceZoneId() == null ? null : zoneLabel.get(l.getSourceZoneId()), l.getNotes());
        }).toList();

        List<String> adaptationTexts = adaptations.stream()
                .map(a -> a.getCategory() + (a.getSourceLayoutId() == null ? "" : " (Layout "
                        + layoutLabel.get(a.getSourceLayoutId()) + ")") + ": " + a.getDescription())
                .toList();

        List<TpsGenerationRequest.ProductSpec> products = Stream.of(
                        lines.stream().map(ActualBomLine::getSkuId), skus.values().stream(),
                        wallItems.stream().map(ProjectWallItem::getSkuId)).flatMap(Function.identity())
                .distinct().sorted().map(specs::get).filter(Objects::nonNull)
                .map(s -> new TpsGenerationRequest.ProductSpec(s.getSkuId(), s.getName(), dimensions(s), s.getMaterial(), finish(s),
                        s.getTechnicalSpecifications().get("INSTALLATION_METHOD"),
                        s.getTechnicalSpecifications().entrySet().stream()
                                .filter(e -> !"INSTALLATION_METHOD".equals(e.getKey()))
                                .sorted(Map.Entry.comparingByKey())
                                .map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining("; "))))
                .toList();

        return new TpsGenerationRequest(p.getConfigurationDesignId(), p.getName(), p.getSiteName(), p.getSiteAddress(),
                p.getSourceDesignId(), p.getSourceDesignName(), p.getSourcePublicationReference(), p.getApprovedBy(),
                p.getApprovedAt(), p.getApprovalReference(), p.getProtectionReference(), p.getProtectedAt(), layoutSpecs, placementSpecs, bom,
                adaptationTexts, products, productsFixedAtProtection);
    }

    /** The layout starts at the published position, in proportion to the customer's wall. */
    private static TpsGenerationRequest.WallSpec wall(ProjectLayout l, PublishedDesignApi.WallView published) {
        if (l.getWallWidthMm() == null || published == null) {
            return null;
        }
        return new TpsGenerationRequest.WallSpec(l.getWallWidthMm(), l.getWallHeightMm(), published.widthMm(),
                published.heightMm(),
                published.layoutXMm().multiply(l.getWallWidthMm()).divide(published.widthMm(), 3, RoundingMode.HALF_UP),
                published.layoutYMm().multiply(l.getWallHeightMm()).divide(published.heightMm(), 3, RoundingMode.HALF_UP));
    }

    private static String finish(ProtectedProduct s) {
        return Stream.of(s.getColourName(), s.getFinishCode()).filter(Objects::nonNull).collect(Collectors.joining(" / "));
    }

    private static String dimensions(ProtectedProduct s) {
        Function<BigDecimal, String> f = v -> v == null ? "–" : v.setScale(0, RoundingMode.HALF_UP).toPlainString();
        if (s.getWidthMm() == null && s.getHeightMm() == null && s.getThicknessMm() == null) {
            return "";
        }
        return f.apply(s.getWidthMm()) + " × " + f.apply(s.getHeightMm()) + " × " + f.apply(s.getThicknessMm()) + " mm";
    }
}
