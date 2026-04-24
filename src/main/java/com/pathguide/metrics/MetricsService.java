package com.pathguide.metrics;

import com.pathguide.config.StorageConfig;
import com.pathguide.landmark.config.LandmarkFeatures;
import com.pathguide.lang.LocalizationSettings;
import com.pathguide.update.UpdateSettings;
import java.util.Objects;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bukkit.plugin.java.JavaPlugin;

public final class MetricsService {

    // Set real bStats id on release.
    private static final int BSTATS_PLUGIN_ID = 30859;

    private final Metrics metrics;

    public MetricsService(
        JavaPlugin plugin,
        MetricsSettings metricsSettings,
        LocalizationSettings localizationSettings,
        StorageConfig storageConfig,
        UpdateSettings updateSettings,
        LandmarkFeatures landmarkFeatures
    ) {
        Objects.requireNonNull(plugin, "plugin");
        if (!metricsSettings.enabled() || BSTATS_PLUGIN_ID <= 0) {
            this.metrics = null;
            return;
        }

        this.metrics = new Metrics(plugin, BSTATS_PLUGIN_ID);
        metrics.addCustomChart(new SimplePie("language", localizationSettings::localeCode));
        metrics.addCustomChart(new SimplePie("storage_type", () -> storageConfig.type().name().toLowerCase()));
        metrics.addCustomChart(new SimplePie("update_checker_enabled", () -> Boolean.toString(updateSettings.enabled())));
        metrics.addCustomChart(new SimplePie("sign_registration_enabled", () -> Boolean.toString(landmarkFeatures.signRegistrationEnabled())));
        metrics.addCustomChart(new SimplePie("private_landmarks_enabled", () -> Boolean.toString(landmarkFeatures.privateLandmarksEnabled())));
    }

    public boolean isActive() {
        return metrics != null;
    }
}
