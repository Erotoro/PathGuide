package com.pathguide.navigation.format;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DirectionFormatterTest {

    private final DirectionFormatter formatter = new DirectionFormatter();

    @Test
    void pointsForwardWhenTargetIsAhead() {
        assertThat(formatter.formatArrow(0.0F, 0.0D, 20.0D)).isEqualTo("↑");
    }

    @Test
    void pointsRightWhenTargetIsRightOfFacing() {
        assertThat(formatter.formatArrow(0.0F, -20.0D, 0.0D)).isEqualTo("→");
    }

    @Test
    void pointsBehindWhenTargetIsBehindPlayer() {
        assertThat(formatter.formatArrow(0.0F, 0.0D, -20.0D)).isEqualTo("↓");
    }

    @Test
    void pointsDiagonalForFrontRightTargets() {
        assertThat(formatter.formatArrow(0.0F, -20.0D, 20.0D)).isEqualTo("↗");
    }
}
