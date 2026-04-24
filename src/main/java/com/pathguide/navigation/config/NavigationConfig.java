package com.pathguide.navigation.config;

import org.bukkit.configuration.file.FileConfiguration;

public record NavigationConfig(
    long updateIntervalTicks,
    double arrivalRadiusBlocks,
    boolean compassEnabled,
    boolean actionBarEnabled
) {

    public static NavigationConfig from(FileConfiguration configuration) {
        return new NavigationConfig(
            Math.max(5L, configuration.getLong("navigation.update-interval-ticks", 20L)),
            Math.max(1.0D, configuration.getDouble("navigation.arrival-radius", 6.0D)),
            booleanWithFallback(configuration, "navigation.compass-enabled", "navigation.enable-compass", true),
            booleanWithFallback(configuration, "navigation.action-bar-enabled", "navigation.enable-action-bar", true)
        );
    }

    private static boolean booleanWithFallback(
        FileConfiguration configuration,
        String modernPath,
        String legacyPath,
        boolean fallback
    ) {
        if (configuration.isSet(modernPath)) {
            return configuration.getBoolean(modernPath, fallback);
        }
        return configuration.getBoolean(legacyPath, fallback);
    }
}
