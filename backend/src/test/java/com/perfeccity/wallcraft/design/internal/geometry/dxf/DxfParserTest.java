package com.perfeccity.wallcraft.design.internal.geometry.dxf;

import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Arc;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Line;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.Polyline;
import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput.SourceUnit;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** GR-31: LINE, LWPOLYLINE, POLYLINE and ARC are read from DXF; units come from $INSUNITS. */
class DxfParserTest {

    private final DxfParser parser = new DxfParser();

    private static String dxf(String header, String entities) {
        return "0\nSECTION\n2\nHEADER\n" + header + "0\nENDSEC\n0\nSECTION\n2\nENTITIES\n" + entities
                + "0\nENDSEC\n0\nEOF\n";
    }

    private DxfDocument parse(String header, String entities) {
        return parser.parse(dxf(header, entities).getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void readsLine() {
        DxfDocument d = parse("", "0\nLINE\n5\nA1\n8\nDIV\n10\n100\n20\n0\n11\n100\n21\n2800\n");
        assertThat(d.entities()).singleElement().satisfies(e -> {
            assertThat(e.id()).isEqualTo("HA1");
            assertThat(e.layer()).isEqualTo("DIV");
            assertThat(e.supported()).isTrue();
            assertThat(e.primitive()).isEqualTo(new Line("HA1", 100, 0, 100, 2800));
        });
    }

    @Test
    void readsLwPolylineWithBulgeAndClosedFlag() {
        DxfDocument d = parse("", "0\nLWPOLYLINE\n8\n0\n90\n3\n70\n1\n10\n0\n20\n0\n42\n0.5\n10\n100\n20\n0\n10\n100\n20\n100\n");
        Polyline p = (Polyline) d.entities().get(0).primitive();
        assertThat(p.closed()).isTrue();
        assertThat(p.vertices()).hasSize(3);
        assertThat(p.vertices().get(0).bulge()).isEqualTo(0.5);
        assertThat(p.vertices().get(1).bulge()).isZero();
    }

    @Test
    void readsPolylineWithVertexAndSeqend() {
        DxfDocument d = parse("", "0\nPOLYLINE\n5\nP1\n8\nDIV\n66\n1\n70\n0\n"
                + "0\nVERTEX\n8\nDIV\n10\n0\n20\n1000\n"
                + "0\nVERTEX\n8\nDIV\n10\n500\n20\n1000\n42\n0.25\n"
                + "0\nVERTEX\n8\nDIV\n10\n1000\n20\n1000\n"
                + "0\nSEQEND\n"
                + "0\nLINE\n10\n0\n20\n0\n11\n1\n21\n1\n");
        assertThat(d.entities()).hasSize(2);
        assertThat(d.entities().get(0).type()).isEqualTo("POLYLINE");
        Polyline p = (Polyline) d.entities().get(0).primitive();
        assertThat(p.closed()).isFalse();
        assertThat(p.vertices()).extracting(v -> v.x()).containsExactly(0.0, 500.0, 1000.0);
        assertThat(p.vertices().get(1).bulge()).isEqualTo(0.25);
        // The entity after SEQEND is still read.
        assertThat(d.entities().get(1).type()).isEqualTo("LINE");
    }

    @Test
    void readsArc() {
        DxfDocument d = parse("", "0\nARC\n10\n500\n20\n500\n40\n250\n50\n0\n51\n90\n");
        assertThat(d.entities().get(0).primitive()).isEqualTo(new Arc("E1", 500, 500, 250, 0, 90));
    }

    @Test
    void unsupportedEntityIsReportedNotSelected() {
        DxfDocument d = parse("", "0\nCIRCLE\n10\n0\n20\n0\n40\n5\n");
        assertThat(d.entities().get(0).supported()).isFalse();
        List<String> problems = new ArrayList<>();
        assertThat(DxfParser.select(d, List.of("E1", "E9"), problems)).isEmpty();
        assertThat(problems).hasSize(2);
    }

    @Test
    void unitsComeFromInsunits() {
        assertThat(parse("9\n$INSUNITS\n70\n6\n", "").unit()).isEqualTo(SourceUnit.METRES);
        DxfDocument unitless = parse("", "");
        assertThat(unitless.unit()).isEqualTo(SourceUnit.MILLIMETRES);
        assertThat(unitless.unitDeclared()).isFalse();
    }

    @Test
    void malformedNumbersAreRejected() {
        assertThatThrownBy(() -> parse("", "0\nLINE\n10\nabc\n20\n0\n11\n1\n21\n1\n"))
                .isInstanceOf(DxfParser.DxfFormatException.class);
    }
}
