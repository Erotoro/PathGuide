package com.pathguide.landmark.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class LandmarkFeaturesTest {

    @Test
    void readsModernLandmarkFeatureKeys() {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("landmarks.creation.sign-registration-enabled", false);
        configuration.set("landmarks.creation.private-landmarks-enabled", false);

        LandmarkFeatures features = LandmarkFeatures.from(configuration);

        assertThat(features.signRegistrationEnabled()).isFalse();
        assertThat(features.privateLandmarksEnabled()).isFalse();
    }
}
