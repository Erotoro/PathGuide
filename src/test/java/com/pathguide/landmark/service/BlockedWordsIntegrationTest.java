package com.pathguide.landmark.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import com.pathguide.landmark.name.LandmarkNameNormalizer;
import java.io.File;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BlockedWordsIntegrationTest {

    @Test
    void blockedWords_realResourceFile_loadsWithoutException() {
        File file = new File("src/main/resources/blocked-words.yml");

        assertThatNoException().isThrownBy(() -> WordFilterSettings.from(file));
    }

    @Test
    void blockedWords_exactList_isNotEmpty() {
        WordFilterSettings settings = WordFilterSettings.from(new File("src/main/resources/blocked-words.yml"));

        assertThat(settings.exactWords()).isNotEmpty();
    }

    @Test
    void blockedWords_containsList_isNotEmpty() {
        WordFilterSettings settings = WordFilterSettings.from(new File("src/main/resources/blocked-words.yml"));

        assertThat(settings.containsWords()).isNotEmpty();
    }

    @Test
    void blockedWords_reservedList_isNotEmpty() {
        WordFilterSettings settings = WordFilterSettings.from(new File("src/main/resources/blocked-words.yml"));

        assertThat(settings.reservedNames()).isNotEmpty();
    }

    @Test
    void blockedWords_exactMatch_preventsCreation() {
        LandmarkService service = serviceWithRealBlockedWords();

        LandmarkMutationResult result = service.createPlayerLandmark(
            UUID.randomUUID(),
            "world",
            1,
            64,
            1,
            "admin",
            LandmarkVisibility.PRIVATE
        );

        assertThat(result.status()).isEqualTo(LandmarkMutationStatus.VALIDATION_FAILED);
        assertThat(result.validation().orElseThrow().status()).isEqualTo(LandmarkValidationStatus.EXACT_BLOCKED);
    }

    @Test
    void blockedWords_containsMatch_preventsCreation() {
        LandmarkService service = serviceWithRealBlockedWords();

        LandmarkMutationResult result = service.createPlayerLandmark(
            UUID.randomUUID(),
            "world",
            2,
            64,
            2,
            "river market",
            LandmarkVisibility.PRIVATE
        );

        assertThat(result.status()).isEqualTo(LandmarkMutationStatus.VALIDATION_FAILED);
        assertThat(result.validation().orElseThrow().status()).isEqualTo(LandmarkValidationStatus.CONTAINS_BLOCKED);
    }

    @Test
    void blockedWords_cleanName_allowsCreation() {
        LandmarkService service = serviceWithRealBlockedWords();

        LandmarkMutationResult result = service.createPlayerLandmark(
            UUID.randomUUID(),
            "world",
            3,
            64,
            3,
            "forestcamp",
            LandmarkVisibility.PRIVATE
        );

        assertThat(result.status()).isEqualTo(LandmarkMutationStatus.CREATED);
    }

    private LandmarkService serviceWithRealBlockedWords() {
        InMemoryRepository repository = new InMemoryRepository();
        LandmarkValidationService validationService = new LandmarkValidationService(
            new LandmarkNameNormalizer(),
            new WordFilterService(WordFilterSettings.from(new File("src/main/resources/blocked-words.yml"))),
            repository,
            new LandmarkRules(3, 32, 2, 16, "^[a-zA-Z0-9 _\\-']+$", LandmarkVisibility.PRIVATE, LandmarkVisibility.PUBLIC, 10, "[Landmark]")
        );
        return new LandmarkService(repository, validationService);
    }

    private static final class InMemoryRepository implements DatabaseLandmarkRepository {
        private final List<Landmark> landmarks = new ArrayList<>();
        private long nextId = 1L;

        @Override
        public Landmark create(Landmark landmark) {
            Landmark stored = landmark.withId(nextId++);
            landmarks.add(stored);
            return stored;
        }

        @Override
        public boolean delete(long landmarkId) {
            return landmarks.removeIf(l -> l.requireId() == landmarkId);
        }

        @Override
        public Landmark rename(long landmarkId, String newOriginalName, String newNormalizedName, Instant updatedAt) {
            Landmark current = findById(landmarkId).orElseThrow();
            Landmark updated = new Landmark(current.id(), current.ownerUuid(), current.worldName(), current.x(), current.y(), current.z(), newOriginalName, newNormalizedName, current.visibility(), current.markerWorld(), current.markerX(), current.markerY(), current.markerZ(), current.createdAt(), updatedAt, current.description());
            landmarks.removeIf(l -> l.requireId() == landmarkId);
            landmarks.add(updated);
            return updated;
        }

        @Override
        public Landmark updateVisibility(long landmarkId, LandmarkVisibility visibility, Instant updatedAt) {
            Landmark current = findById(landmarkId).orElseThrow();
            Landmark updated = new Landmark(current.id(), current.ownerUuid(), current.worldName(), current.x(), current.y(), current.z(), current.originalName(), current.normalizedName(), visibility, current.markerWorld(), current.markerX(), current.markerY(), current.markerZ(), current.createdAt(), updatedAt, current.description());
            landmarks.removeIf(l -> l.requireId() == landmarkId);
            landmarks.add(updated);
            return updated;
        }

        @Override public Optional<Landmark> findById(long landmarkId) { return landmarks.stream().filter(l -> l.requireId() == landmarkId).findFirst(); }
        @Override public Optional<Landmark> findByExactNormalizedName(String normalizedName) { return landmarks.stream().filter(l -> l.normalizedName().equals(normalizedName)).findFirst(); }
        @Override public Optional<Landmark> findPublicByNormalizedName(String normalizedName) { return landmarks.stream().filter(l -> l.visibility() == LandmarkVisibility.PUBLIC && l.normalizedName().equals(normalizedName)).findFirst(); }
        @Override public Optional<Landmark> findPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName) { return landmarks.stream().filter(l -> l.visibility() == LandmarkVisibility.PRIVATE && l.ownerUuid().equals(ownerUuid) && l.normalizedName().equals(normalizedName)).findFirst(); }
        @Override public List<Landmark> listPublicLandmarks() { return landmarks.stream().filter(l -> l.visibility() == LandmarkVisibility.PUBLIC).sorted(Comparator.comparing(Landmark::normalizedName)).toList(); }
        @Override public List<Landmark> listOwnerLandmarks(UUID ownerUuid) { return landmarks.stream().filter(l -> l.ownerUuid().equals(ownerUuid)).sorted(Comparator.comparing(Landmark::normalizedName)).toList(); }
        @Override public Optional<Landmark> findByMarkerLocation(String worldName, int x, int y, int z) { return landmarks.stream().filter(l -> l.markerWorld().equals(worldName) && l.markerX() == x && l.markerY() == y && l.markerZ() == z).findFirst(); }
        @Override public boolean existsPublicByNormalizedName(String normalizedName, Long excludedLandmarkId) { return landmarks.stream().anyMatch(l -> l.visibility() == LandmarkVisibility.PUBLIC && l.normalizedName().equals(normalizedName) && (excludedLandmarkId == null || l.requireId() != excludedLandmarkId)); }
        @Override public boolean existsPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName, Long excludedLandmarkId) { return landmarks.stream().anyMatch(l -> l.visibility() == LandmarkVisibility.PRIVATE && l.ownerUuid().equals(ownerUuid) && l.normalizedName().equals(normalizedName) && (excludedLandmarkId == null || l.requireId() != excludedLandmarkId)); }
        @Override public List<Landmark> inspectByNormalizedName(String normalizedName) { return landmarks.stream().filter(l -> l.normalizedName().equals(normalizedName)).toList(); }
    }
}
