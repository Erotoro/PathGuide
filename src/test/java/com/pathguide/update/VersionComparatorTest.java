package com.pathguide.update;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class VersionComparatorTest {

    private final PluginVersionComparator comparator = new PluginVersionComparator();

    @Test
    void ignoresLeadingVAndComparesNumericSegments() {
        assertThat(comparator.isNewer("v1.2.0", "1.1.9")).isTrue();
    }

    @Test
    void treatsSnapshotAsOlderThanRelease() {
        assertThat(comparator.isNewer("1.0.0", "1.0.0-SNAPSHOT")).isTrue();
    }

    @Test
    void rejectsOlderVersions() {
        assertThat(comparator.isNewer("1.4.0", "1.5.0")).isFalse();
    }
}
