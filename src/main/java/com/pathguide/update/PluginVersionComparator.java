package com.pathguide.update;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PluginVersionComparator {

    public boolean isNewer(String candidateVersion, String currentVersion) {
        ParsedVersion candidate = parse(candidateVersion);
        ParsedVersion current = parse(currentVersion);

        int maxSize = Math.max(candidate.parts().size(), current.parts().size());
        for (int index = 0; index < maxSize; index++) {
            int left = index < candidate.parts().size() ? candidate.parts().get(index) : 0;
            int right = index < current.parts().size() ? current.parts().get(index) : 0;
            if (left != right) {
                return left > right;
            }
        }

        if (candidate.snapshot() != current.snapshot()) {
            return !candidate.snapshot();
        }

        return false;
    }

    private ParsedVersion parse(String version) {
        String normalized = version == null ? "" : version.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("v")) {
            normalized = normalized.substring(1);
        }
        boolean snapshot = normalized.contains("snapshot") || normalized.contains("-pre") || normalized.contains("beta") || normalized.contains("alpha");
        String numeric = normalized.split("[-+]")[0];
        String[] segments = numeric.split("\\.");
        List<Integer> parts = new ArrayList<>();
        for (String segment : segments) {
            try {
                parts.add(Integer.parseInt(segment.replaceAll("[^0-9]", "")));
            } catch (NumberFormatException exception) {
                parts.add(0);
            }
        }
        return new ParsedVersion(parts, snapshot);
    }

    private record ParsedVersion(List<Integer> parts, boolean snapshot) {
    }
}
