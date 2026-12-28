package com.perfeccity.wallcraft.project.internal.check;

import com.perfeccity.wallcraft.product.api.ProductRole;
import com.perfeccity.wallcraft.product.api.ProductSpecification;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Compares the typed quantities of wall panels with the areas they must cover. Quantities stay typed inputs that already
 * include wastage: this only reports a shortfall or a panel the project does not use, and never calculates, changes or
 * suggests a quantity. More than the area needs is expected and is not reported.
 */
public final class PanelQuantityCheck {

    private PanelQuantityCheck() {
    }

    /** One Zone with the panel it holds in the project. */
    public record Zone(String layout, String zone, String panelSku, BigDecimal areaMm2) {
    }

    /** One PRIMARY line. A line without a Zone covers its Layout; one without a Layout covers the whole project. */
    public record Line(int lineNo, String layout, String zone, String sku, BigDecimal quantity, String unit) {
    }

    public static List<String> check(List<Zone> zones, List<Line> lines, Map<String, ProductSpecification> specs) {
        List<String> v = new ArrayList<>();
        Map<String, BigDecimal> perZone = new HashMap<>();
        Map<String, BigDecimal> perLayout = new HashMap<>();
        Map<String, BigDecimal> anywhere = new HashMap<>();
        for (Line l : lines) {
            ProductSpecification s = specs.get(l.sku());
            if (s == null || s.primaryRole() != ProductRole.PANEL) {
                continue;
            }
            boolean used = zones.stream().anyMatch(z -> l.sku().equals(z.panelSku())
                    && (l.layout() == null || l.layout().equals(z.layout()))
                    && (l.zone() == null || l.zone().equals(z.zone())));
            if (!used) {
                v.add("Line " + l.lineNo() + ": panel " + l.sku() + " is not the panel used "
                        + (l.zone() == null ? "there" : "in zone " + l.layout() + "/" + l.zone())
                        + "; choose the colour on the wall, or correct the line");
                continue;
            }
            if (s.coverageSqm() == null) {
                v.add("Line " + l.lineNo() + ": panel " + l.sku() + " has no coverage recorded, so its quantity cannot be "
                        + "checked; Admin must enter it");
                continue;
            }
            if (l.unit() == null || !l.unit().equalsIgnoreCase(s.unitOfMeasure())) {
                v.add("Line " + l.lineNo() + ": the unit must be " + s.unitOfMeasure() + ", as recorded for " + l.sku());
                continue;
            }
            BigDecimal covers = l.quantity().multiply(s.coverageSqm());
            if (l.zone() != null) {
                perZone.merge(l.layout() + "/" + l.zone(), covers, BigDecimal::add);
            } else if (l.layout() != null) {
                perLayout.merge(l.layout() + "|" + l.sku(), covers, BigDecimal::add);
            } else {
                anywhere.merge(l.sku(), covers, BigDecimal::add);
            }
        }
        for (Zone z : zones) {
            if (z.panelSku() == null) {
                continue;
            }
            BigDecimal needed = z.areaMm2().divide(BigDecimal.valueOf(1_000_000), 6, RoundingMode.HALF_UP);
            BigDecimal open = needed.subtract(perZone.getOrDefault(z.layout() + "/" + z.zone(), BigDecimal.ZERO));
            open = take(perLayout, z.layout() + "|" + z.panelSku(), open);
            open = take(anywhere, z.panelSku(), open);
            if (open.signum() > 0) {
                v.add("Zone " + z.layout() + "/" + z.zone() + ": the typed quantity of " + z.panelSku()
                        + " does not cover the area; " + square(needed.subtract(open)) + " of " + square(needed)
                        + " m² is covered");
            }
        }
        return v;
    }

    /** Uses a shared line's coverage for what is still open, and returns what stays open. */
    private static BigDecimal take(Map<String, BigDecimal> pool, String key, BigDecimal open) {
        BigDecimal available = pool.getOrDefault(key, BigDecimal.ZERO);
        if (open.signum() <= 0 || available.signum() <= 0) {
            return open;
        }
        BigDecimal used = open.min(available);
        pool.put(key, available.subtract(used));
        return open.subtract(used);
    }

    private static String square(BigDecimal m2) {
        return m2.setScale(2, RoundingMode.DOWN).toPlainString();
    }
}
