package com.pathguide.navigation.service;

import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.landmark.model.Landmark;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class LandmarkLookupService {

    private final DatabaseLandmarkRepository repository;

    public LandmarkLookupService(DatabaseLandmarkRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public Optional<Landmark> findNavigableLandmark(UUID playerId, String normalizedName) {
        return repository.findPrivateByOwnerAndNormalizedName(playerId, normalizedName)
            .or(() -> repository.findPublicByNormalizedName(normalizedName));
    }
}
