package com.pathguide.landmark.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Pattern;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class LandmarkRulesTest {

    @Test
    void fallsBackToDefaultAllowedPatternWhenConfiguredPatternIsInvalid() {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("landmarks.naming.allowed-characters", "[unclosed");

        LandmarkRules rules = LandmarkRules.from(configuration);
        Pattern pattern = rules.allowedCharactersPattern();

        assertThat(rules.allowedCharactersRegex()).isEqualTo("^[a-zA-Z0-9 _\\-']+$");
        assertThat(pattern.matcher("Valid Name-123").matches()).isTrue();
        assertThat(pattern.matcher("Name@Invalid").matches()).isFalse();
    }
}
