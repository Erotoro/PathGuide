package com.pathguide.lang;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class LocalizationResourcesTest {

    @Test
    void englishBundleContainsKeysUsedByCommandsAndNavigation() {
        YamlConfiguration configuration = load("en");

        assertThat(configuration.getString("command.common.no-permission")).isNotBlank();
        assertThat(configuration.getString("command.common.players-only")).isNotBlank();
        assertThat(configuration.getString("navigation.stopped.manual")).isNotBlank();
        assertThat(configuration.getString("navigation.stopped.arrived")).isNotBlank();
        assertThat(configuration.getString("navigation.stopped.removed")).isNotBlank();
        assertThat(configuration.getString("navigation.stopped.other-world")).isNotBlank();
        assertThat(configuration.getString("path-share-sent")).isNotBlank();
        assertThat(configuration.getString("path-share-received")).isNotBlank();
        assertThat(configuration.getString("path-share-target-offline")).isNotBlank();
        assertThat(configuration.getString("path-share-no-permission")).isNotBlank();
        assertThat(configuration.getString("path-goto-invalid-coords")).isNotBlank();
        assertThat(configuration.getString("path-goto-started")).isNotBlank();
        assertThat(configuration.getString("path-death-no-location")).isNotBlank();
        assertThat(configuration.getString("path-death-started")).isNotBlank();
        assertThat(configuration.getString("path-death-display-name")).isNotBlank();
        assertThat(configuration.getString("path-death-other-world")).isNotBlank();
        assertThat(configuration.getString("landmark-description-too-long")).isNotBlank();
        assertThat(configuration.getString("landmark-info-description")).isNotBlank();
    }

    @Test
    void russianBundleIsStoredAsReadableRussianText() {
        YamlConfiguration configuration = load("ru");

        assertThat(configuration.getString("navigation.started")).contains("Маршрут");
        assertThat(configuration.getString("landmark.created")).contains("Ориентир");
    }

    @Test
    void ukrainianBundleIsStoredAsReadableUkrainianText() {
        YamlConfiguration configuration = load("ua");

        assertThat(configuration.getString("navigation.started")).contains("Маршрут");
        assertThat(configuration.getString("landmark.created")).contains("Орієнтир");
    }

    private YamlConfiguration load(String code) {
        return YamlConfiguration.loadConfiguration(
            new File("src/main/resources/lang/" + code + ".yml")
        );
    }
}
