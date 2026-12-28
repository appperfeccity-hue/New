package com.perfeccity.wallcraft.design.internal.wallitem;

import com.perfeccity.wallcraft.product.api.ProductClearance;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Furniture and decor lights on one wall (decision 4a): inside the real wall, not overlapping each other, and with their
 * recorded clearance free. Crossing Zones and extending past the Layout are allowed. Reports only; corrects nothing.
 */
public final class WallItemRules {

    private WallItemRules() {
    }

    /** One product on the wall in millimetres, with its recorded clearance (null when not recorded). */
    public record Item(String skuId, BigDecimal x, BigDecimal y, BigDecimal width, BigDecimal height,
                       ProductClearance clearance) {

        private Box body() {
            return new Box(x, y, x.add(width), y.add(height));
        }

        /** The body with its side clearances. Front clearance is free as long as nothing overlaps the item. */
        private Box space() {
            if (clearance == null || !clearance.required()) {
                return body();
            }
            return new Box(x.subtract(clearance.leftMm()), y.subtract(clearance.belowMm()),
                    x.add(width).add(clearance.rightMm()), y.add(height).add(clearance.aboveMm()));
        }

        private String at() {
            return skuId + " at " + x.stripTrailingZeros().toPlainString() + ", " + y.stripTrailingZeros().toPlainString();
        }
    }

    private record Box(BigDecimal left, BigDecimal bottom, BigDecimal right, BigDecimal top) {

        /** Touching edges do not overlap. */
        boolean overlaps(Box o) {
            return left.compareTo(o.right) < 0 && o.left.compareTo(right) < 0
                    && bottom.compareTo(o.top) < 0 && o.bottom.compareTo(top) < 0;
        }

        boolean inside(BigDecimal width, BigDecimal height) {
            return left.signum() >= 0 && bottom.signum() >= 0 && right.compareTo(width) <= 0 && top.compareTo(height) <= 0;
        }
    }

    /** A problem and the positions in the given list of the one or two items that cause it. */
    public record Finding(String message, List<Integer> items) {
    }

    public static List<String> check(String layoutLabel, BigDecimal wallWidth, BigDecimal wallHeight, List<Item> items) {
        return findings(layoutLabel, wallWidth, wallHeight, items).stream().map(Finding::message).toList();
    }

    public static List<Finding> findings(String layoutLabel, BigDecimal wallWidth, BigDecimal wallHeight,
                                         List<Item> items) {
        List<Finding> v = new ArrayList<>();
        String wall = "Wall of layout " + layoutLabel + ": ";
        for (int i = 0; i < items.size(); i++) {
            Item a = items.get(i);
            if (!a.body().inside(wallWidth, wallHeight)) {
                v.add(new Finding(wall + a.at() + " extends past the wall", List.of(i)));
            } else if (!a.space().inside(wallWidth, wallHeight)) {
                v.add(new Finding(wall + a.at() + " does not have its clearance within the wall", List.of(i)));
            }
            for (int j = i + 1; j < items.size(); j++) {
                Item b = items.get(j);
                if (a.body().overlaps(b.body())) {
                    v.add(new Finding(wall + a.at() + " overlaps " + b.at(), List.of(i, j)));
                } else if (a.space().overlaps(b.body()) || b.space().overlaps(a.body())) {
                    v.add(new Finding(wall + a.at() + " and " + b.at() + " are too close: a recorded clearance is not free",
                            List.of(i, j)));
                }
            }
        }
        return v;
    }
}
