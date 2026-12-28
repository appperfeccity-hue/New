package com.perfeccity.wallcraft.design.internal.publication;

import com.perfeccity.wallcraft.design.internal.layout.Layout;
import com.perfeccity.wallcraft.design.internal.template.DesignTemplate;
import com.perfeccity.wallcraft.design.internal.zone.Zone;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The facts a published design must state (contract 2, build plan step 3A). The same checks run when a fact is saved
 * and again at publication, because a Layout or Zone can change in between. Nothing is filled in or corrected.
 */
public final class DesignFactsPolicy {

    /** Drawn sizes come from geometry in double precision; a hundredth of a millimetre is not a difference. */
    private static final double TOLERANCE_MM = 0.01;

    private DesignFactsPolicy() {
    }

    /** What publication still needs. */
    public static List<String> missingOrInvalid(DesignTemplate design, List<Layout> layouts,
                                                Map<Long, List<Zone>> zonesByLayout) {
        List<String> v = new ArrayList<>();
        if (design.getWallPurpose() == null) {
            v.add("The wall purpose is not stated");
        }
        if (design.getRoom() == null) {
            v.add("The room is not stated");
        }
        if (design.getLightingType() == null) {
            v.add("The lighting type is not stated (none, Profile or Cove)");
        }
        for (Layout l : layouts) {
            if (!l.onWall()) {
                v.add("Layout " + l.getLabel() + " does not state the wall it was drawn for");
            } else {
                v.addAll(wall(l, l.getWallWidthMm(), l.getWallHeightMm(), l.getWallXMm(), l.getWallYMm()));
            }
            for (Zone z : zonesByLayout.getOrDefault(l.getLayoutId(), List.of())) {
                if (z.limited()) {
                    v.addAll(limits(z, z.getMinWidthMm(), z.getMaxWidthMm(), z.getMinHeightMm(), z.getMaxHeightMm()));
                } else if (z.rectangular()) {
                    v.add("Zone " + l.getLabel() + "/" + z.getLabel() + " has no size limits; for a fixed Zone, use its "
                            + "drawn size as both minimum and maximum");
                }
            }
        }
        return v;
    }

    /** The Layout must lie completely on its wall. */
    public static List<String> wall(Layout l, BigDecimal width, BigDecimal height, BigDecimal x, BigDecimal y) {
        String name = "Layout " + l.getLabel();
        if (Stream.of(width, height).anyMatch(n -> n == null || n.signum() <= 0 || tooLarge(n))
                || Stream.of(x, y).anyMatch(n -> n == null || n.signum() < 0 || tooLarge(n))) {
            return List.of(name + ": give the wall width and height, and the Layout's distance from the left and the "
                    + "bottom of the wall (0 or more), up to 100 000 mm");
        }
        List<String> v = new ArrayList<>();
        if (x.add(l.getWidthMm()).compareTo(width) > 0) {
            v.add(name + " extends past the wall width");
        }
        if (y.add(l.getHeightMm()).compareTo(height) > 0) {
            v.add(name + " extends past the wall height");
        }
        return v;
    }

    /** Limits exist only for a rectangular Zone and must include the size it was drawn at. */
    public static List<String> limits(Zone z, BigDecimal minW, BigDecimal maxW, BigDecimal minH, BigDecimal maxH) {
        String name = "Zone " + z.getLabel();
        if (!z.rectangular()) {
            return List.of(name + " is not rectangular, so it cannot be resized and takes no limits");
        }
        if (Stream.of(minW, maxW, minH, maxH).anyMatch(n -> n == null || n.signum() <= 0 || tooLarge(n))) {
            return List.of(name + ": give a minimum and a maximum width and height above 0, up to 100 000 mm");
        }
        List<String> v = new ArrayList<>();
        range(name + " width", minW, maxW, z.drawnWidthMm(), v);
        range(name + " height", minH, maxH, z.drawnHeightMm(), v);
        return v;
    }

    private static void range(String what, BigDecimal min, BigDecimal max, double drawn, List<String> v) {
        if (min.compareTo(max) > 0) {
            v.add(what + ": the minimum is above the maximum");
        } else if (drawn < min.doubleValue() - TOLERANCE_MM || drawn > max.doubleValue() + TOLERANCE_MM) {
            v.add(what + ": the drawn size is outside the limits");
        }
    }

    private static boolean tooLarge(BigDecimal n) {
        return n.compareTo(BigDecimal.valueOf(100_000)) > 0;
    }
}
