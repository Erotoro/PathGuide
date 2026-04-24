package com.pathguide.lang;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class LocalizationKeyParityTest {

    @Test
    void lang_en_allRequiredKeysPresent() {
        Set<String> keys = keys("en");

        assertThat(keys).contains(
            "command.common.no-permission",
            "command.path.find-usage",
            "command.path.create-usage",
            "command.path.remove-usage",
            "command.path.rename-usage",
            "command.path.privacy-usage",
            "command.path.info-usage",
            "path-goto-invalid-coords",
            "path-death-no-location",
            "landmark.validation.too-many-words"
        );
    }

    @Test
    void lang_ru_allRequiredKeysPresent() {
        Set<String> keys = keys("ru");

        assertThat(keys).contains(
            "command.common.no-permission",
            "command.path.find-usage",
            "command.path.create-usage",
            "command.path.remove-usage",
            "command.path.rename-usage",
            "command.path.privacy-usage",
            "command.path.info-usage",
            "path-goto-invalid-coords",
            "path-death-no-location",
            "landmark.validation.too-many-words"
        );
    }

    @Test
    void lang_ua_allRequiredKeysPresent() {
        Set<String> keys = keys("ua");

        assertThat(keys).contains(
            "command.common.no-permission",
            "command.path.find-usage",
            "command.path.create-usage",
            "command.path.remove-usage",
            "command.path.rename-usage",
            "command.path.privacy-usage",
            "command.path.info-usage",
            "path-goto-invalid-coords",
            "path-death-no-location",
            "landmark.validation.too-many-words"
        );
    }

    @Test
    void lang_ru_noExtraKeysNotInEn() {
        Set<String> en = keys("en");
        Set<String> ru = keys("ru");

        assertThat(ru).isSubsetOf(en);
    }

    @Test
    void lang_ua_noExtraKeysNotInEn() {
        Set<String> en = keys("en");
        Set<String> ua = keys("ua");

        assertThat(ua).isSubsetOf(en);
    }

    @Test
    void lang_en_ru_ua_keySetsIdentical() {
        Set<String> en = keys("en");
        Set<String> ru = keys("ru");
        Set<String> ua = keys("ua");

        assertThat(ru).isEqualTo(en);
        assertThat(ua).isEqualTo(en);
    }

    private Set<String> keys(String locale) {
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(new File("src/main/resources/lang/" + locale + ".yml"));
        ConfigurationSection root = configuration;
        return root.getKeys(true);
    }
}
