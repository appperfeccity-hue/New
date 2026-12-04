package com.perfeccity.wallcraft.design.internal.zone;

import com.perfeccity.wallcraft.design.internal.geometry.GeometryEngine;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Line;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.SourceUnit;
import com.perfeccity.wallcraft.design.internal.geometry.ValidatedGeometry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** GR-07, GR-08, GR-17, AC-29, AC-30: maximum five Zones per Layout, one Zone per bounded Face. */
class ZoneAssociationTest {

    private static ValidatedGeometry verticalStrips(int faces) {
        List<GeometryInput.Primitive> dividers = new ArrayList<>();
        for (int i = 1; i < faces; i++) {
            double x = 6000.0 * i / faces;
            dividers.add(new Line("D" + i, x, 0, x, 2800));
        }
        return new GeometryEngine().process(new GeometryInput(6000, 2800, SourceUnit.MILLIMETRES, 0, 0, dividers));
    }

    @Test
    void fiveFacesAreAccepted() {
        ValidatedGeometry g = verticalStrips(5);
        assertThat(ZoneAssociation.check(g)).isEmpty();
        assertThat(ZoneAssociation.associate(1L, g)).hasSize(5);
    }

    @Test
    void sixFacesAreRejected() {
        ValidatedGeometry g = verticalStrips(6);
        assertThat(g.boundedFaces()).hasSize(6);
        assertThat(ZoneAssociation.check(g)).singleElement().asString().contains("GR-17");
    }

    @Test
    void zonesMapOneToOneToBoundedFaces() {
        ValidatedGeometry g = verticalStrips(3);
        List<Zone> zones = ZoneAssociation.associate(1L, g);
        assertThat(zones).extracting(Zone::getLabel).containsExactly("Z1", "Z2", "Z3");
    }
}
