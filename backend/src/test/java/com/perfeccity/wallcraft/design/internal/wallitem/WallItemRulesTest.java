package com.perfeccity.wallcraft.design.internal.wallitem;

import com.perfeccity.wallcraft.design.internal.wallitem.WallItemRules.Item;
import com.perfeccity.wallcraft.product.api.ProductClearance;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WallItemRulesTest {

    private static BigDecimal n(int v) {
        return BigDecimal.valueOf(v);
    }

    private static Item item(String sku, int x, int y, int width, int height, ProductClearance c) {
        return new Item(sku, n(x), n(y), n(width), n(height), c);
    }

    private static ProductClearance clear(int left, int right, int above, int below) {
        return new ProductClearance(true, n(left), n(right), n(above), n(below), n(400));
    }

    private static List<String> check(Item... items) {
        return WallItemRules.check("A", n(4000), n(2800), List.of(items));
    }

    @Test
    void itemsInsideTheWallThatTouchArePermitted() {
        assertThat(check(item("S1", 0, 0, 600, 400, null), item("S2", 600, 0, 600, 400, null),
                item("S3", 0, 400, 600, 400, null), item("S4", 3400, 2400, 600, 400, null))).isEmpty();
    }

    @Test
    void anItemPastAnyEdgeOfTheWallIsReported() {
        assertThat(check(item("S", 3401, 0, 600, 400, null))).singleElement().asString().contains("extends past the wall");
        assertThat(check(item("S", 0, 2401, 600, 400, null))).singleElement().asString().contains("extends past the wall");
    }

    @Test
    void overlapIsReportedOnceForAPair() {
        assertThat(check(item("S1", 0, 0, 600, 400, null), item("S2", 599, 399, 600, 400, null)))
                .singleElement().asString().contains("S1 at 0, 0 overlaps S2 at 599, 399");
    }

    @Test
    void recordedClearanceMustBeFreeOfOtherItemsAndWithinTheWall() {
        Item door = item("CABINET", 1000, 0, 600, 700, clear(0, 50, 100, 0));
        assertThat(check(door, item("S", 1650, 0, 600, 400, null))).isEmpty();
        assertThat(check(door, item("S", 1649, 0, 600, 400, null))).singleElement().asString().contains("too close");
        assertThat(check(item("S", 1000, 799, 600, 40, null), door)).singleElement().asString().contains("too close");
        assertThat(check(item("CABINET", 3400, 0, 600, 700, clear(0, 50, 0, 0)))).singleElement().asString()
                .contains("clearance within the wall");
    }

    @Test
    void twoClearancesMayShareTheSameFreeSpace() {
        assertThat(check(item("C1", 0, 0, 600, 700, clear(0, 50, 0, 0)), item("C2", 650, 0, 600, 700, clear(50, 0, 0, 0))))
                .isEmpty();
    }
}
