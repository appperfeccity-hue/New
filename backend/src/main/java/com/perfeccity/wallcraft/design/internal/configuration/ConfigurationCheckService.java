package com.perfeccity.wallcraft.design.internal.configuration;

import com.perfeccity.wallcraft.design.api.ConfigurationCheckApi;
import com.perfeccity.wallcraft.design.api.PublishedDesignApi;
import com.perfeccity.wallcraft.design.api.PublishedDesignApi.LayoutView;
import com.perfeccity.wallcraft.design.api.PublishedDesignApi.PlacementView;
import com.perfeccity.wallcraft.design.api.PublishedDesignApi.PublishedDesign;
import com.perfeccity.wallcraft.design.api.PublishedDesignApi.WallItemView;
import com.perfeccity.wallcraft.design.api.PublishedDesignApi.ZoneView;
import com.perfeccity.wallcraft.design.api.ReferenceBomApi;
import com.perfeccity.wallcraft.design.internal.wallitem.WallItemRules;
import com.perfeccity.wallcraft.product.api.ProductQueryApi;
import com.perfeccity.wallcraft.product.api.ProductRole;
import com.perfeccity.wallcraft.product.api.ProductSpecification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The checks of contract 3 that need the published design. Reads Design and Product Truth; writes nothing. */
@Service
@Transactional(readOnly = true)
public class ConfigurationCheckService implements ConfigurationCheckApi {

    private static final double TOLERANCE_MM = ZoneFill.TOLERANCE_MM;

    private final PublishedDesignApi designs;
    private final ReferenceBomApi referenceBoms;
    private final ProductQueryApi products;

    public ConfigurationCheckService(PublishedDesignApi designs, ReferenceBomApi referenceBoms, ProductQueryApi products) {
        this.designs = designs;
        this.referenceBoms = referenceBoms;
        this.products = products;
    }

    @Override
    public Result check(Request r) {
        PublishedDesign design = designs.getPublication(r.designId(), r.publicationReference()).orElse(null);
        if (design == null) {
            return new Result(List.of(new Finding("DESIGN_UNAVAILABLE", "The content of publication "
                    + r.publicationReference() + " is no longer available, so the project cannot be checked",
                    Resolution.DESIGNER)));
        }
        if (!design.reference().selectable()) {
            return new Result(List.of(new Finding("DESIGN_INCOMPLETE", "The design was published before designs had to "
                    + "state their walls and Zone limits, so this project cannot be checked. The Designer must complete a "
                    + "copy, and a new project must start from it", Resolution.DESIGNER)));
        }
        List<Finding> f = new ArrayList<>();
        if (!design.reference().wallPurpose().equals(r.wallPurpose())
                || !design.reference().wallType().equals(r.wallType())) {
            f.add(new Finding("WALL_DOES_NOT_MATCH", r.wallPurpose() == null || r.wallType() == null
                    ? "State the purpose and shape of the customer's wall"
                    : "The design is for another wall purpose or wall shape", Resolution.CONSULTANT));
        }
        Map<String, ProductSpecification> specs = specifications(design, r);
        boolean fittings = hasLightsOrTrims(design, r, specs);
        Map<Long, LayoutValues> values = r.layouts().stream()
                .collect(Collectors.toMap(LayoutValues::layoutId, Function.identity()));
        for (LayoutView l : design.layouts()) {
            LayoutValues v = values.get(l.layoutId());
            if (v == null || v.wallWidthMm() == null || v.wallHeightMm() == null) {
                f.add(new Finding("WALL_NOT_ENTERED", "Enter the customer's wall width and height for layout " + l.label(),
                        Resolution.CONSULTANT));
                continue;
            }
            checkLayout(l, v, f);
            checkZones(l, v, f);
            checkPanels(l, v, specs, f);
            checkFurniture(l, v, specs, f);
            if (fittings && !r.furnitureChecked() && !v.includedWallItems().isEmpty() && changed(l, v)) {
                f.add(new Finding("FURNITURE_NOT_CHECKED", "Layout " + l.label() + " differs from the published size: confirm "
                        + "that the furniture does not block the installation, access or use of lights and trims",
                        Resolution.CONSULTANT));
            }
        }
        return new Result(f);
    }

    // ------------------------------------------------------------------ layout and zones

    /** The Layout follows the wall in proportion, width and height each on their own. */
    private static void checkLayout(LayoutView l, LayoutValues v, List<Finding> f) {
        if (differs(v.layoutWidthMm(), inProportion(l.widthMm(), v.wallWidthMm(), l.wall().widthMm()))
                || differs(v.layoutHeightMm(), inProportion(l.heightMm(), v.wallHeightMm(), l.wall().heightMm()))) {
            f.add(new Finding("LAYOUT_NOT_IN_PROPORTION", "Layout " + l.label() + " does not follow the wall in proportion; "
                    + "enter the wall again", Resolution.CONSULTANT));
        }
    }

    private static BigDecimal inProportion(BigDecimal drawn, BigDecimal wall, BigDecimal drawnFor) {
        return drawn.multiply(wall).divide(drawnFor, 3, RoundingMode.HALF_UP);
    }

    private static void checkZones(LayoutView l, LayoutValues v, List<Finding> f) {
        Map<Long, ZoneSize> sizes = sizes(v);
        if (l.zones().stream().anyMatch(z -> z.limits() == null)) {
            // Another shape cannot be resized, so nothing in its Layout can.
            if (changed(l, v)) {
                f.add(new Finding("FIXED_SHAPE", "Layout " + l.label() + " has a Zone that is not rectangular, so it can be "
                        + "used only at its published size. The Designer must make a design for this wall",
                        Resolution.DESIGNER));
            }
            return;
        }
        List<ZoneFill.Zone> fill = new ArrayList<>();
        for (ZoneView z : l.zones()) {
            ZoneSize s = sizes.get(z.zoneId());
            String name = "Zone " + l.label() + "/" + z.label();
            if (s == null || s.widthMm() == null || s.heightMm() == null) {
                f.add(new Finding("ZONE_SIZE_MISSING", name + " has no size", Resolution.CONSULTANT));
                continue;
            }
            if (outside(s.widthMm(), z.limits().minWidthMm(), z.limits().maxWidthMm())
                    || outside(s.heightMm(), z.limits().minHeightMm(), z.limits().maxHeightMm())) {
                f.add(new Finding("ZONE_OUTSIDE_LIMITS", name + " is outside the limits set by the Designer. If no permitted "
                        + "size fits this wall, the Designer must make a design for it", Resolution.CONSULTANT));
            }
            double left = z.polygon().stream().mapToDouble(p -> p[0]).min().orElse(0);
            double bottom = z.polygon().stream().mapToDouble(p -> p[1]).min().orElse(0);
            fill.add(new ZoneFill.Zone(left, bottom, left + z.drawnWidthMm(), bottom + z.drawnHeightMm(),
                    s.widthMm().doubleValue(), s.heightMm().doubleValue()));
        }
        if (fill.size() == l.zones().size() && !ZoneFill.fills(v.layoutWidthMm().doubleValue(),
                v.layoutHeightMm().doubleValue(), fill)) {
            f.add(new Finding("ZONES_DO_NOT_FILL", "The Zones do not fill layout " + l.label()
                    + " exactly: there is a gap or an overlap", Resolution.CONSULTANT));
        }
    }

    /** Whether the wall or any Zone differs from what the Designer published. */
    private static boolean changed(LayoutView l, LayoutValues v) {
        Map<Long, ZoneSize> sizes = sizes(v);
        return differs(v.wallWidthMm(), l.wall().widthMm()) || differs(v.wallHeightMm(), l.wall().heightMm())
                || l.zones().stream().filter(z -> z.limits() != null).anyMatch(z -> {
                    ZoneSize s = sizes.get(z.zoneId());
                    return s == null || differs(s.widthMm(), BigDecimal.valueOf(z.drawnWidthMm()))
                            || differs(s.heightMm(), BigDecimal.valueOf(z.drawnHeightMm()));
                });
    }

    // ------------------------------------------------------------------ panels and colours

    private static void checkPanels(LayoutView l, LayoutValues v, Map<String, ProductSpecification> specs,
                                    List<Finding> f) {
        Map<Long, ZoneSize> sizes = sizes(v);
        Set<Long> known = new HashSet<>();
        for (ZoneView z : l.zones()) {
            for (PlacementView p : z.placements()) {
                known.add(p.placementId());
                String sku = v.colours().getOrDefault(p.placementId(), p.skuId());
                if (!sku.equals(p.skuId()) && !p.offeredColours().contains(sku)) {
                    f.add(new Finding("COLOUR_NOT_OFFERED", "The design does not offer " + sku + " for zone " + l.label() + "/"
                            + z.label(), Resolution.CONSULTANT));
                }
                ProductSpecification s = specs.get(sku);
                if (!"PRIMARY".equals(p.classification()) || s == null || s.primaryRole() != ProductRole.PANEL) {
                    continue;
                }
                double height = z.limits() != null && sizes.get(z.zoneId()) != null
                        && sizes.get(z.zoneId()).heightMm() != null
                        ? sizes.get(z.zoneId()).heightMm().doubleValue() : z.drawnHeightMm();
                if (s.heightMm() == null) {
                    f.add(new Finding("PANEL_HEIGHT_MISSING", "Product " + sku + " has no height recorded",
                            Resolution.ADMIN));
                } else if (height > s.heightMm().doubleValue() + TOLERANCE_MM) {
                    f.add(new Finding("TALLER_THAN_PANEL", "Zone " + l.label() + "/" + z.label() + " is taller than panel "
                            + sku + ". This stays blocked until the rule for tall walls is decided (A5)",
                            Resolution.OPEN_DECISION));
                }
            }
        }
        if (!known.containsAll(v.colours().keySet())) {
            f.add(new Finding("COLOUR_NOT_OFFERED", "A colour was chosen for a placement that is not in layout " + l.label(),
                    Resolution.CONSULTANT));
        }
    }

    // ------------------------------------------------------------------ furniture and decor lights

    /** Positions are the Designer's and stay the same distance from the left edge and the floor of the wall. */
    private static void checkFurniture(LayoutView l, LayoutValues v, Map<String, ProductSpecification> specs,
                                       List<Finding> f) {
        List<WallItemView> included = new ArrayList<>();
        List<WallItemRules.Item> items = new ArrayList<>();
        for (WallItemView i : l.wallItems()) {
            if (!v.includedWallItems().contains(i.wallItemId())) {
                if (i.required()) {
                    f.add(new Finding("REQUIRED_ITEM_LEFT_OUT", i.skuId() + " is required by the design and cannot be left out",
                            Resolution.CONSULTANT));
                }
                continue;
            }
            ProductSpecification s = specs.get(i.skuId());
            if (s == null || s.widthMm() == null || s.heightMm() == null || s.clearance() == null) {
                f.add(new Finding("PRODUCT_FACT_MISSING", "Product " + i.skuId() + " has no size or clearance recorded",
                        Resolution.ADMIN));
                continue;
            }
            included.add(i);
            items.add(new WallItemRules.Item(i.skuId(), i.xMm(), i.yMm(), s.widthMm(), s.heightMm(), s.clearance()));
        }
        for (WallItemRules.Finding x : WallItemRules.findings(l.label(), v.wallWidthMm(), v.wallHeightMm(), items)) {
            boolean optional = x.items().stream().anyMatch(n -> !included.get(n).required());
            f.add(new Finding("FURNITURE_DOES_NOT_FIT", x.message() + (optional ? ". Leave out an optional item"
                    : ". The item is required, so the Designer must make a design for this wall"),
                    optional ? Resolution.CONSULTANT : Resolution.DESIGNER));
        }
    }

    private boolean hasLightsOrTrims(PublishedDesign design, Request r, Map<String, ProductSpecification> specs) {
        if (!"NONE".equals(design.reference().lightingType())) {
            return true;
        }
        Stream<String> bom = referenceBoms.getReferenceBomOfPublication(r.designId(), r.publicationReference())
                .orElse(List.of()).stream().map(ReferenceBomApi.ReferenceBomLineView::skuId);
        Map<String, ProductSpecification> all = new HashMap<>(specs);
        Set<String> ids = bom.collect(Collectors.toSet());
        all.putAll(products.getProducts(ids));
        return all.values().stream().anyMatch(s -> s.primaryRole() == ProductRole.SUPPORTING_PRODUCT);
    }

    // ------------------------------------------------------------------ helpers

    private Map<String, ProductSpecification> specifications(PublishedDesign design, Request r) {
        Set<String> ids = new HashSet<>();
        for (LayoutView l : design.layouts()) {
            l.zones().forEach(z -> z.placements().forEach(p -> ids.add(p.skuId())));
            l.wallItems().forEach(i -> ids.add(i.skuId()));
        }
        r.layouts().forEach(v -> ids.addAll(v.colours().values()));
        return products.getProducts(ids);
    }

    private static Map<Long, ZoneSize> sizes(LayoutValues v) {
        return v.zones().stream().collect(Collectors.toMap(ZoneSize::zoneId, Function.identity(), (a, b) -> b));
    }

    private static boolean differs(BigDecimal a, BigDecimal b) {
        return a == null || a.subtract(b).abs().doubleValue() > TOLERANCE_MM;
    }

    private static boolean outside(BigDecimal value, BigDecimal min, BigDecimal max) {
        return value.doubleValue() < min.doubleValue() - TOLERANCE_MM
                || value.doubleValue() > max.doubleValue() + TOLERANCE_MM;
    }
}
