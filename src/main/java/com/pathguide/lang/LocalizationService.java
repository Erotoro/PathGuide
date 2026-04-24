package com.pathguide.lang;

import java.io.File;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class LocalizationService {

    private static final String DEFAULT_LOCALE = "en";
    private static final String PREFIX_KEY = "general.prefix";

    private final JavaPlugin plugin;
    private final LocalizationSettings settings;
    private final Map<String, YamlConfiguration> bundles;
    private final MiniMessage miniMessage;

    public LocalizationService(JavaPlugin plugin, LocalizationSettings settings) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.bundles = new ConcurrentHashMap<>();
        this.miniMessage = MiniMessage.miniMessage();
    }

    public void load() {
        saveDefaultLanguageResources();
        bundles.clear();
        bundles.put("en", loadBundle("en"));
        bundles.put("ru", loadBundle("ru"));
        bundles.put("ua", loadBundle("ua"));
    }

    public String get(Player player, String key) {
        return get(player, key, Collections.emptyMap());
    }

    public String get(String key) {
        return get(settings.localeCode(), key, Collections.emptyMap());
    }

    public String get(String key, Map<String, String> placeholders) {
        return get(settings.localeCode(), key, placeholders);
    }

    public String get(Player player, String key, Map<String, String> placeholders) {
        return get(settings.localeCode(), key, placeholders);
    }

    public String get(String localeCode, String key, Map<String, String> placeholders) {
        return resolve(localeCode, key, placeholders);
    }

    public Component component(Player player, String key) {
        return component(player, key, Collections.emptyMap(), true);
    }

    public Component component(Player player, String key, Map<String, String> placeholders) {
        return component(player, key, placeholders, true);
    }

    public Component component(Player player, String key, Map<String, String> placeholders, boolean includePrefix) {
        return component(settings.localeCode(), key, placeholders, includePrefix);
    }

    public Component component(String key, Map<String, String> placeholders) {
        return component(settings.localeCode(), key, placeholders, true);
    }

    public Component component(String localeCode, String key, Map<String, String> placeholders, boolean includePrefix) {
        String resolved = resolve(localeCode, key, placeholders);
        if (includePrefix && settings.chatPrefixEnabled()) {
            String prefix = resolve(localeCode, PREFIX_KEY, Collections.emptyMap());
            if (!prefix.isBlank()) {
                resolved = prefix + resolved;
            }
        }
        return miniMessage.deserialize(resolved);
    }

    public void send(CommandSender sender, String key) {
        sender.sendMessage(component(settings.localeCode(), key, Collections.emptyMap(), true));
    }

    public void send(CommandSender sender, String key, Map<String, String> placeholders) {
        sender.sendMessage(component(settings.localeCode(), key, placeholders, true));
    }

    public void send(Player player, String key) {
        player.sendMessage(component(player, key, Collections.emptyMap(), true));
    }

    public void send(Player player, String key, Map<String, String> placeholders) {
        player.sendMessage(component(player, key, placeholders, true));
    }

    private String resolve(String localeCode, String key, Map<String, String> placeholders) {
        YamlConfiguration preferred = bundles.getOrDefault(localeCode, bundles.get(DEFAULT_LOCALE));
        String value = preferred.getString(key);
        if (value == null) {
            value = bundles.get(DEFAULT_LOCALE).getString(key, key);
        }

        String resolved = value;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            String safeValue = miniMessage.escapeTags(Objects.requireNonNullElse(entry.getValue(), ""));
            resolved = resolved.replace("{" + entry.getKey() + "}", safeValue);
        }

        return resolved;
    }

    private YamlConfiguration loadBundle(String code) {
        File file = new File(plugin.getDataFolder(), "lang/" + code + ".yml");
        return YamlConfiguration.loadConfiguration(file);
    }

    private void saveDefaultLanguageResources() {
        saveResourceIfAbsent("lang/en.yml");
        saveResourceIfAbsent("lang/ru.yml");
        saveResourceIfAbsent("lang/ua.yml");
    }

    private void saveResourceIfAbsent(String path) {
        File file = new File(plugin.getDataFolder(), path);
        if (!file.exists()) {
            plugin.saveResource(path, false);
        }
    }
}
