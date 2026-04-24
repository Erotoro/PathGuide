package com.pathguide.landmark.name;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public final class LandmarkNameNormalizer {

    private static final Pattern MULTIPLE_SPACES = Pattern.compile("\\s+");
    private static final Pattern NON_ALNUM_SPACE = Pattern.compile("[^\\p{IsAlphabetic}\\p{IsDigit} ]");

    public String normalizeForLookup(String input) {
        Objects.requireNonNull(input, "input");
        String collapsed = MULTIPLE_SPACES.matcher(input.trim()).replaceAll(" ");
        return collapsed.toLowerCase(Locale.ROOT);
    }

    public String normalizeForComparison(String input, boolean stripSymbols) {
        String normalized = normalizeForLookup(input);
        if (!stripSymbols) {
            return normalized;
        }

        String stripped = NON_ALNUM_SPACE.matcher(normalized).replaceAll("");
        return MULTIPLE_SPACES.matcher(stripped.trim()).replaceAll(" ");
    }
}
