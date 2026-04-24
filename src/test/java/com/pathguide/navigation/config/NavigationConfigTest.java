package com.pathguide.navigation.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class NavigationConfigTest {

    @Test
    void readsModernCompassAndActionBarKeys() {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("navigation.update-interval-ticks", 40L);
        configuration.set("navigation.arrival-radius", 8.0D);
        configuration.set("navigation.compass-enabled", false);
        configuration.set("navigation.action-bar-enabled", false);

        NavigationConfig config = NavigationConfig.from(configuration);

        assertThat(config.updateIntervalTicks()).isEqualTo(40L);
        assertThat(config.arrivalRadiusBlocks()).isEqualTo(8.0D);
        assertThat(config.compassEnabled()).isFalse();
        assertThat(config.actionBarEnabled()).isFalse();
    }
}
