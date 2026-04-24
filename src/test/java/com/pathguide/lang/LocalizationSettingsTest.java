package com.pathguide.lang;

import static org.assertj.core.api.Assertions.assertThat;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class LocalizationSettingsTest {

    @Test
    void prefersLocaleKeyWhenPresent() {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("locale", "ru");
        configuration.set("lang", "en");

        LocalizationSettings settings = LocalizationSettings.from(configuration);

        assertThat(settings.localeCode()).isEqualTo("ru");
    }

    @Test
    void prefersGeneralLocaleOverLegacyKeys() {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("general.locale", "ua");
        configuration.set("locale", "ru");
        configuration.set("lang", "en");

        LocalizationSettings settings = LocalizationSettings.from(configuration);

        assertThat(settings.localeCode()).isEqualTo("ua");
    }

    @Test
    void fallsBackToLangKeyWhenLocaleMissing() {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("lang", "ua");

        LocalizationSettings settings = LocalizationSettings.from(configuration);

        assertThat(settings.localeCode()).isEqualTo("ua");
    }

    @Test
    void defaultsToEnglishForBlankOrUnsupportedLocale() {
        YamlConfiguration blankConfiguration = new YamlConfiguration();
        blankConfiguration.set("locale", "   ");

        YamlConfiguration unsupportedConfiguration = new YamlConfiguration();
        unsupportedConfiguration.set("locale", "de");

        assertThat(LocalizationSettings.from(blankConfiguration).localeCode()).isEqualTo("en");
        assertThat(LocalizationSettings.from(unsupportedConfiguration).localeCode()).isEqualTo("en");
    }
}
