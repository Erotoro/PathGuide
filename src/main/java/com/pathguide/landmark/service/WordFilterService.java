package com.pathguide.landmark.service;

import com.pathguide.landmark.name.LandmarkNameNormalizer;
import java.util.Objects;

public final class WordFilterService {

    private final WordFilterSettings settings;
    private final LandmarkNameNormalizer normalizer = new LandmarkNameNormalizer();

    public WordFilterService(WordFilterSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public NameFilterResult evaluate(String rawName) {
        if (!settings.enabled()) {
            return NameFilterResult.allowed();
        }

        String comparable = normalizer.normalizeForComparison(rawName, settings.stripSymbolsForComparison());
        for (String reserved : settings.reservedNames()) {
            if (comparable.equals(reserved)) {
                return NameFilterResult.blocked(NameFilterStatus.RESERVED, reserved);
            }
        }
        for (String exact : settings.exactWords()) {
            if (comparable.equals(exact)) {
                return NameFilterResult.blocked(NameFilterStatus.EXACT_BLOCKED, exact);
            }
        }
        for (String contains : settings.containsWords()) {
            if (comparable.contains(contains)) {
                return NameFilterResult.blocked(NameFilterStatus.CONTAINS_BLOCKED, contains);
            }
        }

        return NameFilterResult.allowed();
    }
}
