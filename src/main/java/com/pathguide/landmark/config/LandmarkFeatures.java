package com.pathguide.landmark.config;

import org.bukkit.configuration.file.FileConfiguration;

public record LandmarkFeatures(
    boolean signRegistrationEnabled,
    boolean privateLandmarksEnabled
) {

    public static LandmarkFeatures from(FileConfiguration configuration) {
        if (configuration.isSet("landmarks.creation.sign-registration-enabled")
            || configuration.isSet("landmarks.creation.private-landmarks-enabled")) {
            return new LandmarkFeatures(
                configuration.getBoolean("landmarks.creation.sign-registration-enabled", true),
                configuration.getBoolean("landmarks.creation.private-landmarks-enabled", true)
            );
        }

        return new LandmarkFeatures(
            configuration.getBoolean("landmark.features.sign-registration-enabled", true),
            configuration.getBoolean("landmark.features.private-landmarks-enabled", true)
        );
    }
}
