package com.perfeccity.wallcraft.design.internal.zone;

import com.perfeccity.wallcraft.design.internal.geometry.PrecisionModel;
import com.perfeccity.wallcraft.design.internal.geometry.ValidatedGeometry;
import com.perfeccity.wallcraft.design.internal.geometry.ValidatedGeometry.FaceResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Mini CAD business logic performed after the engine released a validated DCEL (§12.15 step 20): strict one-to-one
 * Face → Zone association (GR-13 to GR-17, approved OD-1.4) followed by Stage B Zone partition validation (GR-18).
 */
public final class ZoneAssociation {

    public static final int MIN_ZONES = 1;
    public static final int MAX_ZONES = 5;

    private ZoneAssociation() {
    }

    /** Returns the violations; empty when the association is permitted. */
    public static List<String> check(ValidatedGeometry geometry) {
        List<String> v = new ArrayList<>();
        int faces = geometry.boundedFaces().size();
        if (faces < MIN_ZONES) {
            v.add("The subdivision has no bounded Face; at least one Zone is required (GR-07)");
        }
        if (faces > MAX_ZONES) {
            v.add("The selected geometry produces " + faces + " bounded Faces; a wall Layout allows at most "
                    + MAX_ZONES + " Zones, so the candidate geometry is rejected (GR-08, GR-17)");
        }
        return v;
    }

    /** One Zone per bounded Face, none on the Infinite Face (which is never part of the released faces). */
    public static List<Zone> associate(Long layoutId, ValidatedGeometry geometry) {
        List<Zone> zones = new ArrayList<>();
        double total = 0;
        for (FaceResult f : geometry.boundedFaces()) {
            List<List<Double>> polygon = f.polygon().stream().map(p -> List.of(p.x(), p.y())).toList();
            zones.add(new Zone(layoutId, f.index(), "Z" + (f.index() + 1),
                    BigDecimal.valueOf(f.areaMm2()).setScale(3, RoundingMode.HALF_UP),
                    BigDecimal.valueOf(f.centroidX()).setScale(3, RoundingMode.HALF_UP),
                    BigDecimal.valueOf(f.centroidY()).setScale(3, RoundingMode.HALF_UP), polygon, f.adjacentFaces()));
            total += f.areaMm2();
        }
        // Stage B — Σ Zone area = Layout area within tolerance (GR-18). Follows from Stage A under GR-13 to GR-15.
        double layout = geometry.widthMm() * geometry.heightMm();
        if (Math.abs(total - layout) > PrecisionModel.AREA_TOLERANCE_MM2) {
            throw new IllegalStateException("Zone partition does not cover the Layout (GR-18)");
        }
        return zones;
    }
}
