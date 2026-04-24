package com.pathguide.landmark.config;

import org.bukkit.configuration.file.FileConfiguration;

public record LandmarkListDisplaySettings(
    boolean clickableListEnabled,
    boolean hoverDetailsEnabled,
    boolean hoverShowCoordinates,
    boolean hoverShowOwner
) {

    public static LandmarkListDisplaySettings from(FileConfiguration configuration) {
        return new LandmarkListDisplaySettings(
            configuration.getBoolean("landmarks.listing.clickable-list-enabled", true),
            configuration.getBoolean("landmarks.listing.hover-details-enabled", true),
            configuration.getBoolean("landmarks.listing.hover-show-coordinates", true),
            configuration.getBoolean("landmarks.listing.hover-show-owner", true)
        );
    }
}
