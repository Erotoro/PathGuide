package com.pathguide.bootstrap;

import com.pathguide.config.StorageConfig;
import java.io.File;
import java.util.Objects;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class PluginConfigurationLoader {

    private final JavaPlugin plugin;

    public PluginConfigurationLoader(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    public StorageConfig loadStorageConfig() {
        bootstrapDefaults();
        FileConfiguration configuration = plugin.getConfig();
        return StorageConfig.from(configuration);
    }

    public FileConfiguration loadConfiguration() {
        bootstrapDefaults();
        return plugin.getConfig();
    }

    private void bootstrapDefaults() {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists() && !dataFolder.mkdirs()) {
            throw new IllegalStateException("Unable to create plugin data folder: " + dataFolder);
        }

        plugin.saveDefaultConfig();
        saveResourceIfAbsent("blocked-words.yml");
    }

    private void saveResourceIfAbsent(String path) {
        File file = new File(plugin.getDataFolder(), path);
        if (!file.exists()) {
            plugin.saveResource(path, false);
        }
    }
}
