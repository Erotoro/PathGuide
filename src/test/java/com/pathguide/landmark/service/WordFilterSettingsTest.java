package com.pathguide.landmark.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import org.junit.jupiter.api.Test;

class WordFilterSettingsTest {

    @Test
    void loadsDefaultBlockedWordsResource() {
        File blockedWordsFile = new File("src/main/resources/blocked-words.yml");

        WordFilterSettings settings = WordFilterSettings.from(blockedWordsFile);

        assertThat(settings.exactWords()).contains("admin");
        assertThat(settings.containsWords()).contains("market");
        assertThat(settings.reservedNames()).contains("spawn");
    }
}
