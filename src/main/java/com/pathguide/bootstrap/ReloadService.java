package com.pathguide.bootstrap;

import com.pathguide.lang.LocalizationService;
import com.pathguide.lang.LocalizationSettings;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public final class ReloadService {

    private final PathGuidePlugin plugin;

    public ReloadService(PathGuidePlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    public Component reload() {
        boolean reloaded = plugin.reloadApplication();
        LocalizationService localizationService = new LocalizationService(plugin, LocalizationSettings.from(plugin.getConfig()));
        try {
            localizationService.load();
            String key = reloaded ? "command.pathadmin.reload-success" : "command.pathadmin.reload-failure";
            return localizationService.component(key, java.util.Map.of());
        } catch (RuntimeException localizationLoadFailure) {
            return reloaded
                ? Component.text("PathGuide configuration reloaded.", NamedTextColor.GREEN)
                : Component.text("PathGuide reload was not completed. Check console logs.", NamedTextColor.RED);
        }
    }
}
