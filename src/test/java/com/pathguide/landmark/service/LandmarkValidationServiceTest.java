package com.pathguide.landmark.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import com.pathguide.landmark.name.LandmarkNameNormalizer;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LandmarkValidationServiceTest {

    @Test
    void createLandmark_nameTooLong_returnsError() {
        LandmarkValidationService service = serviceWith(List.of(), WordFilterSettings.disabled());

        LandmarkValidationResult result = service.validateForCreate(UUID.randomUUID(), "x".repeat(33), LandmarkVisibility.PRIVATE);

        assertThat(result.status()).isEqualTo(LandmarkValidationStatus.TOO_LONG);
    }

    @Test
    void createLandmark_nameAtExactMaxLength_succeeds() {
        LandmarkValidationService service = serviceWith(List.of(), WordFilterSettings.disabled());

        LandmarkValidationResult result = service.validateForCreate(UUID.randomUUID(), "x".repeat(32), LandmarkVisibility.PRIVATE);

        assertThat(result.status()).isEqualTo(LandmarkValidationStatus.VALID);
    }

    @Test
    void createLandmark_nameWithBlockedExactWord_returnsError() {
        LandmarkValidationService service = serviceWith(
            List.of(),
            new WordFilterSettings(true, Set.of("admin"), Set.of(), Set.of(), false)
        );

        LandmarkValidationResult result = service.validateForCreate(UUID.randomUUID(), "admin", LandmarkVisibility.PRIVATE);

        assertThat(result.status()).isEqualTo(LandmarkValidationStatus.EXACT_BLOCKED);
    }

    @Test
    void createLandmark_nameWithBlockedContainsWord_returnsError() {
        LandmarkValidationService service = serviceWith(
            List.of(),
            new WordFilterSettings(true, Set.of(), Set.of("bank"), Set.of(), false)
        );

        LandmarkValidationResult result = service.validateForCreate(UUID.randomUUID(), "river bank", LandmarkVisibility.PRIVATE);

        assertThat(result.status()).isEqualTo(LandmarkValidationStatus.CONTAINS_BLOCKED);
    }

    @Test
    void createLandmark_nameWithReservedWord_returnsError() {
        LandmarkValidationService service = serviceWith(
            List.of(),
            new WordFilterSettings(true, Set.of(), Set.of(), Set.of("spawn"), false)
        );

        LandmarkValidationResult result = service.validateForCreate(UUID.randomUUID(), "spawn", LandmarkVisibility.PRIVATE);

        assertThat(result.status()).isEqualTo(LandmarkValidationStatus.RESERVED);
    }

    @Test
    void createLandmark_nameWithDisallowedCharacters_returnsError() {
        LandmarkValidationService service = serviceWith(List.of(), WordFilterSettings.disabled());

        LandmarkValidationResult result = service.validateForCreate(UUID.randomUUID(), "home@base", LandmarkVisibility.PRIVATE);

        assertThat(result.status()).isEqualTo(LandmarkValidationStatus.INVALID_CHARACTERS);
    }

    @Test
    void createLandmark_duplicatePublicName_returnsError() {
        Landmark existing = landmark(1L, UUID.randomUUID(), "spawn", LandmarkVisibility.PUBLIC);
        LandmarkValidationService service = serviceWith(List.of(existing), WordFilterSettings.disabled());

        LandmarkValidationResult result = service.validateForCreate(UUID.randomUUID(), "spawn", LandmarkVisibility.PUBLIC);

        assertThat(result.status()).isEqualTo(LandmarkValidationStatus.DUPLICATE_PUBLIC);
    }

    @Test
    void createLandmark_duplicatePrivateName_samePlayer_returnsError() {
        UUID owner = UUID.randomUUID();
        Landmark existing = landmark(1L, owner, "home", LandmarkVisibility.PRIVATE);
        LandmarkValidationService service = serviceWith(List.of(existing), WordFilterSettings.disabled());

        LandmarkValidationResult result = service.validateForCreate(owner, "home", LandmarkVisibility.PRIVATE);

        assertThat(result.status()).isEqualTo(LandmarkValidationStatus.DUPLICATE_PRIVATE);
    }

    @Test
    void createLandmark_duplicatePrivateName_differentPlayers_succeeds() {
        UUID firstOwner = UUID.randomUUID();
        UUID secondOwner = UUID.randomUUID();
        Landmark existing = landmark(1L, firstOwner, "home", LandmarkVisibility.PRIVATE);
        LandmarkValidationService service = serviceWith(List.of(existing), WordFilterSettings.disabled());

        LandmarkValidationResult result = service.validateForCreate(secondOwner, "home", LandmarkVisibility.PRIVATE);

        assertThat(result.status()).isEqualTo(LandmarkValidationStatus.VALID);
    }

    private LandmarkValidationService serviceWith(List<Landmark> landmarks, WordFilterSettings settings) {
        return new LandmarkValidationService(
            new LandmarkNameNormalizer(),
            new WordFilterService(settings),
            new FakeRepository(landmarks),
            new LandmarkRules(3, 32, 2, 32, "^[a-zA-Z0-9 _\\-']+$", LandmarkVisibility.PRIVATE, LandmarkVisibility.PUBLIC, 10, "[Landmark]")
        );
    }

    private static Landmark landmark(long id, UUID owner, String normalizedName, LandmarkVisibility visibility) {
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

        private FakeRepository(List<Landmark> landmarks) {
            this.landmarks = landmarks;
        }

        @Override public Landmark create(Landmark landmark) { throw new UnsupportedOperationException(); }
        @Override public boolean delete(long landmarkId) { throw new UnsupportedOperationException(); }
        @Override public Landmark rename(long landmarkId, String newOriginalName, String newNormalizedName, Instant updatedAt) { throw new UnsupportedOperationException(); }
        @Override public Landmark updateVisibility(long landmarkId, LandmarkVisibility visibility, Instant updatedAt) { throw new UnsupportedOperationException(); }
        @Override public Optional<Landmark> findById(long landmarkId) { return Optional.empty(); }
        @Override public Optional<Landmark> findByExactNormalizedName(String normalizedName) { return Optional.empty(); }
        @Override public Optional<Landmark> findPublicByNormalizedName(String normalizedName) {
            return landmarks.stream().filter(l -> l.visibility() == LandmarkVisibility.PUBLIC && l.normalizedName().equals(normalizedName)).findFirst();
        }
        @Override public Optional<Landmark> findPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName) {
            return landmarks.stream().filter(l -> l.visibility() == LandmarkVisibility.PRIVATE && l.ownerUuid().equals(ownerUuid) && l.normalizedName().equals(normalizedName)).findFirst();
        }
        @Override public List<Landmark> listPublicLandmarks() { return landmarks.stream().filter(l -> l.visibility() == LandmarkVisibility.PUBLIC).toList(); }
        @Override public List<Landmark> listOwnerLandmarks(UUID ownerUuid) { return landmarks.stream().filter(l -> l.ownerUuid().equals(ownerUuid)).toList(); }
        @Override public Optional<Landmark> findByMarkerLocation(String worldName, int x, int y, int z) { return Optional.empty(); }
        @Override public boolean existsPublicByNormalizedName(String normalizedName, Long excludedLandmarkId) {
            return landmarks.stream().anyMatch(l -> l.visibility() == LandmarkVisibility.PUBLIC && l.normalizedName().equals(normalizedName) && (excludedLandmarkId == null || l.requireId() != excludedLandmarkId));
        }
        @Override public boolean existsPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName, Long excludedLandmarkId) {
            return landmarks.stream().anyMatch(l -> l.visibility() == LandmarkVisibility.PRIVATE && l.ownerUuid().equals(ownerUuid) && l.normalizedName().equals(normalizedName) && (excludedLandmarkId == null || l.requireId() != excludedLandmarkId));
        }
        @Override public List<Landmark> inspectByNormalizedName(String normalizedName) { return List.of(); }
    }
}
