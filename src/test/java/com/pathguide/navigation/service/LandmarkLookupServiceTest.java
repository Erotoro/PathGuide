package com.pathguide.navigation.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LandmarkLookupServiceTest {

    @Test
    void prefersOwnersPrivateLandmarkOverPublicLandmark() {
        UUID owner = UUID.randomUUID();
        Landmark publicLandmark = landmark(1L, UUID.randomUUID(), "market", LandmarkVisibility.PUBLIC);
        Landmark privateLandmark = landmark(2L, owner, "market", LandmarkVisibility.PRIVATE);
        LandmarkLookupService service = new LandmarkLookupService(new FakeRepository(publicLandmark, privateLandmark));

        Optional<Landmark> result = service.findNavigableLandmark(owner, "market");

        assertThat(result).contains(privateLandmark);
    }

    @Test
    void fallsBackToPublicLandmarkWhenPrivateDoesNotExist() {
        UUID owner = UUID.randomUUID();
        Landmark publicLandmark = landmark(1L, UUID.randomUUID(), "market", LandmarkVisibility.PUBLIC);
        LandmarkLookupService service = new LandmarkLookupService(new FakeRepository(publicLandmark));

        Optional<Landmark> result = service.findNavigableLandmark(owner, "market");

        assertThat(result).contains(publicLandmark);
    }

    private Landmark landmark(long id, UUID owner, String normalizedName, LandmarkVisibility visibility) {
        Instant now = Instant.now();
        return new Landmark(
            OptionalLong.of(id),
            owner,
            "world",
            0.0D,
            64.0D,
            0.0D,
            normalizedName,
            normalizedName,
            visibility,
            "world",
            0,
            64,
            0,
            now,
            now
        );
    }

    private static final class FakeRepository implements DatabaseLandmarkRepository {
        private final List<Landmark> landmarks;

        private FakeRepository(Landmark... landmarks) {
            this.landmarks = List.of(landmarks);
        }

        @Override
        public Landmark create(Landmark landmark) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean delete(long landmarkId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Landmark rename(long landmarkId, String newOriginalName, String newNormalizedName, Instant updatedAt) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Landmark updateVisibility(long landmarkId, LandmarkVisibility visibility, Instant updatedAt) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Landmark> findById(long landmarkId) {
            return landmarks.stream().filter(landmark -> landmark.requireId() == landmarkId).findFirst();
        }

        @Override
        public Optional<Landmark> findByExactNormalizedName(String normalizedName) {
            return landmarks.stream().filter(landmark -> landmark.normalizedName().equals(normalizedName)).findFirst();
        }

        @Override
        public Optional<Landmark> findPublicByNormalizedName(String normalizedName) {
            return landmarks.stream()
                .filter(landmark -> landmark.visibility() == LandmarkVisibility.PUBLIC)
                .filter(landmark -> landmark.normalizedName().equals(normalizedName))
                .findFirst();
        }

        @Override
        public Optional<Landmark> findPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName) {
            return landmarks.stream()
                .filter(landmark -> landmark.visibility() == LandmarkVisibility.PRIVATE)
                .filter(landmark -> landmark.ownerUuid().equals(ownerUuid))
                .filter(landmark -> landmark.normalizedName().equals(normalizedName))
                .findFirst();
        }

        @Override
        public List<Landmark> listPublicLandmarks() {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Landmark> listOwnerLandmarks(UUID ownerUuid) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Landmark> findByMarkerLocation(String worldName, int x, int y, int z) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean existsPublicByNormalizedName(String normalizedName, Long excludedLandmarkId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean existsPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName, Long excludedLandmarkId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Landmark> inspectByNormalizedName(String normalizedName) {
            throw new UnsupportedOperationException();
        }
    }
}
