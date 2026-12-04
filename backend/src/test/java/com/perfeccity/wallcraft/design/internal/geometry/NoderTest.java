package com.perfeccity.wallcraft.design.internal.geometry;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NoderTest {

    @Test
    void halfUpRoundingIsSymmetricAndDeterministic() {
        assertThat(Noder.roundDiv(BigInteger.valueOf(5), BigInteger.valueOf(2))).isEqualTo(3);
        assertThat(Noder.roundDiv(BigInteger.valueOf(-5), BigInteger.valueOf(2))).isEqualTo(-2);
        assertThat(Noder.roundDiv(BigInteger.valueOf(7), BigInteger.valueOf(-2))).isEqualTo(-3);
        assertThat(Noder.roundDiv(BigInteger.valueOf(10), BigInteger.valueOf(5))).isEqualTo(2);
    }

    @Test
    void properCrossingSplitsBothSegments() {
        Noder.Result r = Noder.node(List.of(new Seg(new Pt(0, 0), new Pt(10, 10), "a"),
                new Seg(new Pt(0, 10), new Pt(10, 0), "b")));
        assertThat(r.atomic()).hasSize(4);
        assertThat(r.crossings()).isEqualTo(1);
        assertThat(Noder.verifyPlanar(r.atomic())).isEmpty();
    }

    @Test
    void endpointTouchingSplitsTheIntersectedSegment() {
        Noder.Result r = Noder.node(List.of(new Seg(new Pt(0, 0), new Pt(10, 0), "a"),
                new Seg(new Pt(5, 0), new Pt(5, 5), "b")));
        assertThat(r.atomic()).hasSize(3);
    }
}
