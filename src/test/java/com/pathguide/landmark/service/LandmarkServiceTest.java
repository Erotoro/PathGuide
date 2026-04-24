package com.pathguide.landmark.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.data.repository.DuplicateLandmarkException;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import com.pathguide.landmark.name.LandmarkNameNormalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LandmarkServiceTest {

    @Test
    void createUsesValidationAndPersistsLandmark() {
        InMemoryRepository repository = new InMemoryRepository();
        LandmarkService service = service(repository);
        UUID owner = UUID.randomUUID();

        LandmarkMutationResult result = service.createPlayerLandmark(owner, "world", 10, 64, 10, "Market Square", LandmarkVisibility.PRIVATE);

        assertThat(result.status()).isEqualTo(LandmarkMutationStatus.CREATED);
        assertThat(repository.listOwnerLandmarks(owner)).hasSize(1);
        assertThat(repository.listOwnerLandmarks(owner).getFirst().normalizedName()).isEqualTo("market square");
    }

    @Test
    void listAccessibleLandmarksIncludesPublicAndOwnPrivateWithPagination() {
        InMemoryRepository repository = new InMemoryRepository();
        UUID owner = UUID.randomUUID();
        repository.create(sample(owner, "alpha", LandmarkVisibility.PRIVATE, 0));
        repository.create(sample(UUID.randomUUID(), "beta", LandmarkVisibility.PUBLIC, 1));
        repository.create(sample(owner, "gamma", LandmarkVisibility.PRIVATE, 2));

        LandmarkService service = service(repository);
        LandmarkPage page = service.listAccessible(owner, 1);

        assertThat(page.entries()).hasSize(2);
        assertThat(page.totalPages()).isEqualTo(2);
        assertThat(page.entries().get(0).normalizedName()).isEqualTo("alpha");
        assertThat(page.entries().get(1).normalizedName()).isEqualTo("beta");
    }

    @Test
    void createReturnsMarkerOccupiedWhenMarkerAlreadyHasLandmark() {
        InMemoryRepository repository = new InMemoryRepository();
        UUID owner = UUID.randomUUID();
        repository.create(sample(owner, "alpha", LandmarkVisibility.PUBLIC, 10));
        LandmarkService service = service(repository);

        LandmarkMutationResult result = service.createPlayerLandmark(owner, "world", 10, 64, 10, "Beta", LandmarkVisibility.PUBLIC);

        assertThat(result.status()).isEqualTo(LandmarkMutationStatus.MARKER_OCCUPIED);
    }

    @Test
    void renameTranslatesRepositoryDuplicateIntoValidationFailure() {
        DuplicateOnRenameRepository repository = new DuplicateOnRenameRepository();
        UUID owner = UUID.randomUUID();
        repository.create(sample(owner, "alpha", LandmarkVisibility.PUBLIC, 0));
        LandmarkService service = service(repository);

        LandmarkMutationResult result = service.renameOwn(owner, "alpha", "beta");

        assertThat(result.status()).isEqualTo(LandmarkMutationStatus.VALIDATION_FAILED);
        assertThat(result.validation().orElseThrow().status()).isEqualTo(LandmarkValidationStatus.DUPLICATE_PUBLIC);
    }

    @Test
    void privacyUpdateDoesNotRevalidateNameShapeForExistingLandmark() {
        InMemoryRepository repository = new InMemoryRepository();
        UUID owner = UUID.randomUUID();
        Landmark existing = repository.create(legacyNamedLandmark(owner, "my very home", LandmarkVisibility.PUBLIC, 3));
        LandmarkService service = service(repository);

        LandmarkMutationResult result = service.updatePrivacyOwn(owner, existing.normalizedName(), LandmarkVisibility.PRIVATE);

        assertThat(result.status()).isEqualTo(LandmarkMutationStatus.PRIVACY_UPDATED);
    }

    @Test
    void findAccessibleByIdReturnsOwnedPrivateLandmark() {
        InMemoryRepository repository = new InMemoryRepository();
        UUID owner = UUID.randomUUID();
        Landmark stored = repository.create(sample(owner, "alpha", LandmarkVisibility.PRIVATE, 0));
        LandmarkService service = service(repository);

        Optional<Landmark> result = service.findAccessibleById(owner, stored.requireId());

        assertThat(result).contains(stored);
    }

    @Test
    void findAccessibleByIdRejectsPrivateLandmarkOwnedByAnotherPlayer() {
        InMemoryRepository repository = new InMemoryRepository();
        Landmark stored = repository.create(sample(UUID.randomUUID(), "alpha", LandmarkVisibility.PRIVATE, 0));
        LandmarkService service = service(repository);

        Optional<Landmark> result = service.findAccessibleById(UUID.randomUUID(), stored.requireId());

        assertThat(result).isEmpty();
    }

    private LandmarkService service(DatabaseLandmarkRepository repository) {
        return new LandmarkService(
            repository,
            new LandmarkValidationService(
                new LandmarkNameNormalizer(),
                new WordFilterService(WordFilterSettings.disabled()),
                repository,
                new LandmarkRules(3, 32, 2, 16, "^[a-zA-Z0-9 _\\-']+$", LandmarkVisibility.PRIVATE, LandmarkVisibility.PUBLIC, 2, "[Landmark]")
            )
        );
    }

    private Landmark sample(UUID owner, String normalizedName, LandmarkVisibility visibility, int offset) {
        Instant now = Instant.now();
        return Landmark.newLandmark(owner, "world", offset, 64.0D, offset, normalizedName, normalizedName, visibility, "world", offset, 64, offset, now, now);
    }

    private Landmark legacyNamedLandmark(UUID owner, String name, LandmarkVisibility visibility, int offset) {
        Instant now = Instant.now();
        return Landmark.newLandmark(owner, "world", offset, 64.0D, offset, name, name.toLowerCase(), visibility, "world", offset, 64, offset, now, now);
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
            Landmark updated = new Landmark(current.id(), current.ownerUuid(), current.worldName(), current.x(), current.y(), current.z(), newOriginalName, newNormalizedName, current.visibility(), current.markerWorld(), current.markerX(), current.markerY(), current.markerZ(), current.createdAt(), updatedAt);
            landmarks.removeIf(l -> l.requireId() == landmarkId);
            landmarks.add(updated);
            return updated;
        }

        @Override
        public Landmark updateVisibility(long landmarkId, LandmarkVisibility visibility, Instant updatedAt) {
            Landmark current = findById(landmarkId).orElseThrow();
            Landmark updated = new Landmark(current.id(), current.ownerUuid(), current.worldName(), current.x(), current.y(), current.z(), current.originalName(), current.normalizedName(), visibility, current.markerWorld(), current.markerX(), current.markerY(), current.markerZ(), current.createdAt(), updatedAt);
            landmarks.removeIf(l -> l.requireId() == landmarkId);
            landmarks.add(updated);
            return updated;
        }

        @Override public Optional<Landmark> findById(long landmarkId) { return landmarks.stream().filter(l -> l.requireId() == landmarkId).findFirst(); }
        @Override public Optional<Landmark> findByExactNormalizedName(String normalizedName) { return landmarks.stream().filter(l -> l.normalizedName().equals(normalizedName)).findFirst(); }
        @Override public Optional<Landmark> findPublicByNormalizedName(String normalizedName) { return landmarks.stream().filter(l -> l.visibility()==LandmarkVisibility.PUBLIC && l.normalizedName().equals(normalizedName)).findFirst(); }
        @Override public Optional<Landmark> findPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName) { return landmarks.stream().filter(l -> l.visibility()==LandmarkVisibility.PRIVATE && l.ownerUuid().equals(ownerUuid) && l.normalizedName().equals(normalizedName)).findFirst(); }
        @Override public List<Landmark> listPublicLandmarks() { return landmarks.stream().filter(l -> l.visibility()==LandmarkVisibility.PUBLIC).sorted(Comparator.comparing(Landmark::normalizedName)).toList(); }
        @Override public List<Landmark> listOwnerLandmarks(UUID ownerUuid) { return landmarks.stream().filter(l -> l.ownerUuid().equals(ownerUuid)).sorted(Comparator.comparing(Landmark::normalizedName)).toList(); }
        @Override public Optional<Landmark> findByMarkerLocation(String worldName, int x, int y, int z) { return landmarks.stream().filter(l -> l.markerWorld().equals(worldName)&&l.markerX()==x&&l.markerY()==y&&l.markerZ()==z).findFirst(); }
        @Override public boolean existsPublicByNormalizedName(String normalizedName, Long excludedLandmarkId) { return landmarks.stream().anyMatch(l -> l.visibility()==LandmarkVisibility.PUBLIC && l.normalizedName().equals(normalizedName) && (excludedLandmarkId==null || l.requireId()!=excludedLandmarkId)); }
        @Override public boolean existsPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName, Long excludedLandmarkId) { return landmarks.stream().anyMatch(l -> l.visibility()==LandmarkVisibility.PRIVATE && l.ownerUuid().equals(ownerUuid) && l.normalizedName().equals(normalizedName) && (excludedLandmarkId==null || l.requireId()!=excludedLandmarkId)); }
        @Override public List<Landmark> inspectByNormalizedName(String normalizedName) { return landmarks.stream().filter(l -> l.normalizedName().equals(normalizedName)).toList(); }
    }

    private static final class DuplicateOnRenameRepository implements DatabaseLandmarkRepository {
        private final InMemoryRepository delegate = new InMemoryRepository();

        @Override
        public Landmark create(Landmark landmark) {
            return delegate.create(landmark);
        }

        @Override
        public boolean delete(long landmarkId) {
            return delegate.delete(landmarkId);
        }

        @Override
        public Landmark rename(long landmarkId, String newOriginalName, String newNormalizedName, Instant updatedAt) {
            throw new DuplicateLandmarkException("A public landmark with that normalized name already exists.", null);
        }

        @Override
        public Landmark updateVisibility(long landmarkId, LandmarkVisibility visibility, Instant updatedAt) {
            return delegate.updateVisibility(landmarkId, visibility, updatedAt);
        }

        @Override public Optional<Landmark> findById(long landmarkId) { return delegate.findById(landmarkId); }
        @Override public Optional<Landmark> findByExactNormalizedName(String normalizedName) { return delegate.findByExactNormalizedName(normalizedName); }
        @Override public Optional<Landmark> findPublicByNormalizedName(String normalizedName) { return delegate.findPublicByNormalizedName(normalizedName); }
        @Override public Optional<Landmark> findPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName) { return delegate.findPrivateByOwnerAndNormalizedName(ownerUuid, normalizedName); }
        @Override public List<Landmark> listPublicLandmarks() { return delegate.listPublicLandmarks(); }
        @Override public List<Landmark> listOwnerLandmarks(UUID ownerUuid) { return delegate.listOwnerLandmarks(ownerUuid); }
        @Override public Optional<Landmark> findByMarkerLocation(String worldName, int x, int y, int z) { return delegate.findByMarkerLocation(worldName, x, y, z); }
        @Override public boolean existsPublicByNormalizedName(String normalizedName, Long excludedLandmarkId) { return delegate.existsPublicByNormalizedName(normalizedName, excludedLandmarkId); }
        @Override public boolean existsPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName, Long excludedLandmarkId) { return delegate.existsPrivateByOwnerAndNormalizedName(ownerUuid, normalizedName, excludedLandmarkId); }
        @Override public List<Landmark> inspectByNormalizedName(String normalizedName) { return delegate.inspectByNormalizedName(normalizedName); }
    }
}
