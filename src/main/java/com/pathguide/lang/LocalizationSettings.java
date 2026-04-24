package com.pathguide.lang;

import java.util.Locale;
import java.util.Set;
import org.bukkit.configuration.file.FileConfiguration;

public record LocalizationSettings(String localeCode, boolean chatPrefixEnabled) {

    private static final Set<String> SUPPORTED_LOCALES = Set.of("en", "ru", "ua");

    public LocalizationSettings {
        localeCode = normalize(localeCode);
    }

    public static LocalizationSettings from(FileConfiguration configuration) {
        String locale = configuration.getString("general.locale");
        if (locale == null || locale.isBlank()) {
            locale = configuration.getString("locale");
        }
        if (locale == null || locale.isBlank()) {
            locale = configuration.getString("lang", "en");
        }

        return new LocalizationSettings(
            locale,
            configuration.getBoolean("general.chat-prefix-enabled", true)
        );
    }

    private static String normalize(String localeCode) {
        if (localeCode == null || localeCode.isBlank()) {
            return "en";
        }

        String normalized = localeCode.trim().toLowerCase(Locale.ROOT);
        if (normalized.equals("uk")) {
            normalized = "ua";
        }

        return SUPPORTED_LOCALES.contains(normalized) ? normalized : "en";
    }
}
