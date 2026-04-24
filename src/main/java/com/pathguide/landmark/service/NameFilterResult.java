package com.pathguide.landmark.service;

import java.util.Optional;

public record NameFilterResult(NameFilterStatus status, Optional<String> matchedTerm) {

    public static NameFilterResult allowed() {
        return new NameFilterResult(NameFilterStatus.ALLOWED, Optional.empty());
    }

    public static NameFilterResult blocked(NameFilterStatus status, String matchedTerm) {
        return new NameFilterResult(status, Optional.ofNullable(matchedTerm));
    }
}
