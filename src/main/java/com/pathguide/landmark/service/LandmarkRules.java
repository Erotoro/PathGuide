package com.pathguide.landmark.service;

import com.pathguide.landmark.model.LandmarkVisibility;
import java.util.Objects;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import org.bukkit.configuration.file.FileConfiguration;

public record LandmarkRules(
    int minLength,
    int maxLength,
    int maxWords,
    int maxWordLength,
    String allowedCharactersRegex,
    LandmarkVisibility commandDefaultVisibility,
    LandmarkVisibility signDefaultVisibility,
    int listPageSize,
    String signHeader
) {
    private static final Logger LOGGER = Logger.getLogger(LandmarkRules.class.getName());
    private static final String DEFAULT_ALLOWED_CHARACTERS_REGEX = "^[a-zA-Z0-9 _\\-']+$";

    public LandmarkRules {
        if (minLength < 1 || maxLength < minLength) {
            throw new IllegalArgumentException("Invalid landmark name length bounds.");
        }
        if (maxWords < 1) {
            throw new IllegalArgumentException("maxWords must be at least 1.");
        }
        if (maxWordLength < 1) {
            throw new IllegalArgumentException("maxWordLength must be at least 1.");
        }
        Objects.requireNonNull(commandDefaultVisibility, "commandDefaultVisibility");
        Objects.requireNonNull(signDefaultVisibility, "signDefaultVisibility");
        if (listPageSize < 1) {
            throw new IllegalArgumentException("listPageSize must be at least 1.");
        }
        allowedCharactersRegex = safeAllowedCharactersRegex(allowedCharactersRegex);
        signHeader = Objects.requireNonNullElse(signHeader, "[Landmark]");
    }

    public Pattern allowedCharactersPattern() {
        try {
            return Pattern.compile(allowedCharactersRegex);
        } catch (PatternSyntaxException ex) {
            LOGGER.warning("Invalid allowed-pattern: '" + allowedCharactersRegex
                + "'. Using default pattern. Error: " + ex.getMessage());
            return Pattern.compile(DEFAULT_ALLOWED_CHARACTERS_REGEX);
        }
    }

    public static LandmarkRules from(FileConfiguration configuration) {
        return new LandmarkRules(
            intWithFallback(configuration, "landmarks.naming.min-length", "landmark.name.min-length", 3),
            intWithFallback(configuration, "landmarks.naming.max-length", "landmark.name.max-length", 32),
            intWithFallback(configuration, "landmarks.naming.max-words", "landmark.name.max-words", 2),
            intWithFallback(configuration, "landmarks.naming.max-word-length", "landmark.name.max-word-length", 16),
            safeAllowedCharactersRegex(stringWithFallback(
                configuration,
                "landmarks.naming.allowed-characters",
                "landmark.name.allowed-characters",
                DEFAULT_ALLOWED_CHARACTERS_REGEX
            )),
            LandmarkVisibility.valueOf(stringWithFallback(
                configuration,
                "landmarks.creation.command-default-visibility",
                "landmark.defaults.command-visibility",
                "PRIVATE"
            ).toUpperCase()),
            LandmarkVisibility.valueOf(stringWithFallback(
                configuration,
                "landmarks.creation.sign-default-visibility",
                "landmark.defaults.sign-visibility",
                "PUBLIC"
            ).toUpperCase()),
            intWithFallback(configuration, "landmarks.listing.page-size", "landmark.list-page-size", 10),
            firstSignHeader(configuration)
        );
    }

    private static int intWithFallback(FileConfiguration configuration, String modernPath, String legacyPath, int fallback) {
        if (configuration.isSet(modernPath)) {
            return configuration.getInt(modernPath, fallback);
        }
        return configuration.getInt(legacyPath, fallback);
    }

    private static String stringWithFallback(FileConfiguration configuration, String modernPath, String legacyPath, String fallback) {
        if (configuration.isSet(modernPath)) {
            return configuration.getString(modernPath, fallback);
        }
        return configuration.getString(legacyPath, fallback);
    }

    private static String safeAllowedCharactersRegex(String rawPattern) {
        String normalized = Objects.requireNonNullElse(rawPattern, DEFAULT_ALLOWED_CHARACTERS_REGEX);
        try {
            Pattern.compile(normalized);
            return normalized;
        } catch (PatternSyntaxException ex) {
            LOGGER.warning("Invalid allowed-pattern: '" + normalized
                + "'. Using default pattern. Error: " + ex.getMessage());
            return DEFAULT_ALLOWED_CHARACTERS_REGEX;
        }
    }

    private static String firstSignHeader(FileConfiguration configuration) {
        if (configuration.isSet("landmarks.signs.header")) {
            var headers = configuration.getStringList("landmarks.signs.header");
            if (!headers.isEmpty()) {
                return headers.getFirst();
            }
        }
        return configuration.getString("landmark.sign.header", "[Landmark]");
    }
}
