package com.pathguide.landmark.service;

import com.pathguide.landmark.model.Landmark;
import java.util.Optional;

public record LandmarkMutationResult(
    LandmarkMutationStatus status,
    Optional<Landmark> landmark,
    Optional<LandmarkValidationResult> validation
) {

    public static LandmarkMutationResult success(LandmarkMutationStatus status, Landmark landmark) {
        return new LandmarkMutationResult(status, Optional.of(landmark), Optional.empty());
    }

    public static LandmarkMutationResult status(LandmarkMutationStatus status) {
        return new LandmarkMutationResult(status, Optional.empty(), Optional.empty());
    }

    public static LandmarkMutationResult validationFailure(LandmarkValidationResult validation) {
        return new LandmarkMutationResult(LandmarkMutationStatus.VALIDATION_FAILED, Optional.empty(), Optional.of(validation));
    }
}
