package com.pathguide.landmark.service;

import java.io.File;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.configuration.file.YamlConfiguration;

public record WordFilterSettings(
    boolean enabled,
    Set<String> exactWords,
    Set<String> containsWords,
    Set<String> reservedNames,
    boolean stripSymbolsForComparison
) {

    public WordFilterSettings {
        exactWords = sanitize(exactWords);
        containsWords = sanitize(containsWords);
        reservedNames = sanitize(reservedNames);
    }

    public static WordFilterSettings from(File file) {
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);
        return new WordFilterSettings(
            configuration.getBoolean("enabled", true),
            Set.copyOf(configuration.getStringList("exact")),
            Set.copyOf(configuration.getStringList("contains")),
            Set.copyOf(configuration.getStringList("reserved")),
            configuration.getBoolean("normalization.strip-symbols-for-comparison", false)
        );
    }

    public static WordFilterSettings disabled() {
        return new WordFilterSettings(false, Set.of(), Set.of(), Set.of(), false);
    }

    private static Set<String> sanitize(Set<String> values) {
        return values.stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(value -> !value.isEmpty())
            .map(value -> value.toLowerCase(Locale.ROOT))
            .collect(Collectors.toUnmodifiableSet());
    }
}
