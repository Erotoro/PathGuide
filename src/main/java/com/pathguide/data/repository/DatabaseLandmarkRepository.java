package com.pathguide.data.repository;

import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DatabaseLandmarkRepository {

    Landmark create(Landmark landmark);

    boolean delete(long landmarkId);

    Landmark rename(long landmarkId, String newOriginalName, String newNormalizedName, Instant updatedAt);

    Landmark updateVisibility(long landmarkId, LandmarkVisibility visibility, Instant updatedAt);

    Optional<Landmark> findById(long landmarkId);

    Optional<Landmark> findByExactNormalizedName(String normalizedName);

    Optional<Landmark> findPublicByNormalizedName(String normalizedName);

    Optional<Landmark> findPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName);

    List<Landmark> listPublicLandmarks();

    List<Landmark> listOwnerLandmarks(UUID ownerUuid);

    Optional<Landmark> findByMarkerLocation(String worldName, int x, int y, int z);

    boolean existsPublicByNormalizedName(String normalizedName, Long excludedLandmarkId);

    boolean existsPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName, Long excludedLandmarkId);

    List<Landmark> inspectByNormalizedName(String normalizedName);
}
