package com.pathguide.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MetricsSettingsTest {

    @Test
    void defaultsAreEnabled() {
        MetricsSettings settings = MetricsSettings.defaults();

        assertThat(settings.enabled()).isTrue();
    }
}
