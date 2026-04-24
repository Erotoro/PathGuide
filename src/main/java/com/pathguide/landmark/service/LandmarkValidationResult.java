package com.pathguide.landmark.service;

import java.util.Optional;

public record LandmarkValidationResult(
    LandmarkValidationStatus status,
    Optional<String> normalizedName,
    Optional<String> matchedTerm
) {

    public static LandmarkValidationResult valid(String normalizedName) {
        return new LandmarkValidationResult(LandmarkValidationStatus.VALID, Optional.of(normalizedName), Optional.empty());
    }

    public static LandmarkValidationResult invalid(LandmarkValidationStatus status) {
        return new LandmarkValidationResult(status, Optional.empty(), Optional.empty());
    }

    public static LandmarkValidationResult invalid(LandmarkValidationStatus status, String matchedTerm) {
        return new LandmarkValidationResult(status, Optional.empty(), Optional.ofNullable(matchedTerm));
    }
}
