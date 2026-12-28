package com.perfeccity.wallcraft.project.internal.check;

import com.perfeccity.wallcraft.design.api.ConfigurationCheckApi;
import com.perfeccity.wallcraft.product.api.ProductQueryApi;
import com.perfeccity.wallcraft.product.api.ProductRole;
import com.perfeccity.wallcraft.product.api.ProductSpecification;
import com.perfeccity.wallcraft.project.internal.actualbom.ActualBomLine;
import com.perfeccity.wallcraft.project.internal.configuration.ProjectConfiguration;
import com.perfeccity.wallcraft.project.internal.dimensions.ProjectLayout;
import com.perfeccity.wallcraft.project.internal.persistence.ActualBomLineRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectColourRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectLayoutRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectPlacementRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectWallItemRepository;
import com.perfeccity.wallcraft.project.internal.persistence.ProjectZoneRepository;
import com.perfeccity.wallcraft.project.internal.placement.ProjectColour;
import com.perfeccity.wallcraft.project.internal.placement.ProjectPlacement;
import com.perfeccity.wallcraft.project.internal.placement.ProjectWallItem;
import com.perfeccity.wallcraft.project.internal.source.ProjectZone;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * The check a project must pass before its Actual BOM is validated and approved (contract 3). It is made on the values as
 * they are now and is never stored, so there is no old result to rely on.
 */
@Component
public class ProjectCheck {

    private final ConfigurationCheckApi configurationCheck;
    private final ProductQueryApi products;
    private final ProjectLayoutRepository layouts;
    private final ProjectZoneRepository zones;
    private final ProjectPlacementRepository placements;
    private final ProjectColourRepository colours;
    private final ProjectWallItemRepository wallItems;
    private final ActualBomLineRepository bomLines;

    public ProjectCheck(ConfigurationCheckApi configurationCheck, ProductQueryApi products,
                        ProjectLayoutRepository layouts, ProjectZoneRepository zones,
                        ProjectPlacementRepository placements, ProjectColourRepository colours,
                        ProjectWallItemRepository wallItems, ActualBomLineRepository bomLines) {
        this.configurationCheck = configurationCheck;
        this.products = products;
        this.layouts = layouts;
        this.zones = zones;
        this.placements = placements;
        this.colours = colours;
        this.wallItems = wallItems;
        this.bomLines = bomLines;
    }

    /** SKU of each placement in the project: the chosen colour, or the designed one. Keyed by project placement id. */
    public Map<Long, String> skuByPlacement(String projectId) {
        Map<Long, String> out = new HashMap<>();
        placements.findByConfigurationDesignIdOrderById(projectId).forEach(p -> out.put(p.getId(), p.getSkuId()));
        colours.findByConfigurationDesignId(projectId).forEach(c -> out.put(c.getProjectPlacementId(), c.getSkuId()));
        return out;
    }

    public List<ConfigurationCheckApi.Finding> check(ProjectConfiguration p) {
        String id = p.getConfigurationDesignId();
        List<ProjectLayout> allLayouts = layouts.findByConfigurationDesignIdOrderByLabel(id);
        List<ProjectZone> allZones = zones.findByConfigurationDesignIdOrderBySourceLayoutIdAscLabelAsc(id);
        List<ProjectPlacement> allPlacements = placements.findByConfigurationDesignIdOrderById(id);
        List<ProjectWallItem> allItems = wallItems.findByConfigurationDesignIdOrderById(id);
        Map<Long, String> chosen = colours.findByConfigurationDesignId(id).stream()
                .collect(Collectors.toMap(ProjectColour::getProjectPlacementId, ProjectColour::getSkuId));

        List<ConfigurationCheckApi.LayoutValues> values = allLayouts.stream().map(l -> {
            Long layoutId = l.getSourceLayoutId();
            return new ConfigurationCheckApi.LayoutValues(layoutId, l.getWallWidthMm(), l.getWallHeightMm(),
                    l.getActualWidthMm(), l.getActualHeightMm(),
                    allZones.stream().filter(z -> z.getSourceLayoutId().equals(layoutId) && z.getWidthMm() != null)
                            .map(z -> new ConfigurationCheckApi.ZoneSize(z.getSourceZoneId(), z.getWidthMm(),
                                    z.getHeightMm())).toList(),
                    allPlacements.stream().filter(x -> x.getSourceLayoutId().equals(layoutId)
                                    && chosen.containsKey(x.getId()))
                            .collect(Collectors.toMap(ProjectPlacement::getSourcePlacementId, x -> chosen.get(x.getId()))),
                    allItems.stream().filter(i -> i.getSourceLayoutId().equals(layoutId) && i.isIncluded())
                            .map(ProjectWallItem::getSourceWallItemId).collect(Collectors.toSet()));
        }).toList();
        List<ConfigurationCheckApi.Finding> out = new ArrayList<>(configurationCheck.check(
                new ConfigurationCheckApi.Request(p.getSourceDesignId(), p.getSourcePublicationReference(),
                        p.getWallPurpose(), p.getWallType(), values, p.isFurnitureChecked())).findings());
        if (allLayouts.stream().noneMatch(l -> l.getWallWidthMm() == null)) {
            quantities(id, allLayouts, allZones, allPlacements, allItems)
                    .forEach(m -> out.add(new ConfigurationCheckApi.Finding("BOM_DOES_NOT_MATCH_WALL", m,
                            ConfigurationCheckApi.Resolution.CONSULTANT)));
        }
        return out;
    }

    private List<String> quantities(String id, List<ProjectLayout> allLayouts, List<ProjectZone> allZones,
                                    List<ProjectPlacement> allPlacements, List<ProjectWallItem> allItems) {
        List<ActualBomLine> lines = bomLines.findByConfigurationDesignIdOrderByLineNo(id);
        Map<Long, String> skus = skuByPlacement(id);
        Set<String> ids = new HashSet<>(skus.values());
        lines.forEach(l -> ids.add(l.getSkuId()));
        Map<String, ProductSpecification> specs = products.getProducts(ids);
        Map<Long, String> layoutLabel = allLayouts.stream()
                .collect(Collectors.toMap(ProjectLayout::getSourceLayoutId, ProjectLayout::getLabel));
        Map<Long, String> zoneLabel = allZones.stream()
                .collect(Collectors.toMap(ProjectZone::getSourceZoneId, ProjectZone::getLabel));

        List<PanelQuantityCheck.Zone> areas = allZones.stream().map(z -> new PanelQuantityCheck.Zone(
                layoutLabel.get(z.getSourceLayoutId()), z.getLabel(),
                allPlacements.stream().filter(p -> p.getSourceZoneId().equals(z.getSourceZoneId())
                                && "PRIMARY".equals(p.getClassification())).map(p -> skus.get(p.getId()))
                        .filter(sku -> specs.containsKey(sku) && specs.get(sku).primaryRole() == ProductRole.PANEL)
                        .findFirst().orElse(null),
                z.projectAreaMm2())).toList();
        List<PanelQuantityCheck.Line> panels = lines.stream().filter(l -> "PRIMARY".equals(l.getClassification()))
                .map(l -> new PanelQuantityCheck.Line(l.getLineNo(),
                        l.getSourceLayoutId() == null ? null : layoutLabel.get(l.getSourceLayoutId()),
                        l.getSourceZoneId() == null ? null : zoneLabel.get(l.getSourceZoneId()), l.getSkuId(),
                        l.getQuantity(), l.getUnit())).toList();
        List<String> v = new ArrayList<>(PanelQuantityCheck.check(areas, panels, specs));

        // Leaving furniture out, or keeping it, must show in the Actual BOM.
        Map<String, Long> onWall = new TreeMap<>();
        allItems.forEach(i -> onWall.merge(i.getSkuId(), i.isIncluded() ? 1L : 0L, Long::sum));
        onWall.forEach((sku, count) -> {
            BigDecimal typed = lines.stream().filter(l -> sku.equals(l.getSkuId())).map(ActualBomLine::getQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (count == 0 && typed.signum() > 0) {
                v.add(sku + " was left out of the wall but is still in the Actual BOM");
            } else if (typed.compareTo(BigDecimal.valueOf(count)) < 0) {
                v.add(sku + " is on the wall " + count + " time(s), but the Actual BOM has "
                        + typed.stripTrailingZeros().toPlainString());
            }
        });
        return v;
    }
}
