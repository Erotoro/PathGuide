package com.pathguide.landmark.service;

import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.data.repository.DuplicateLandmarkException;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class LandmarkService {

    private final DatabaseLandmarkRepository repository;
    private final LandmarkValidationService validationService;

    public LandmarkService(DatabaseLandmarkRepository repository, LandmarkValidationService validationService) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.validationService = Objects.requireNonNull(validationService, "validationService");
    }

    public LandmarkMutationResult createPlayerLandmark(
        UUID ownerUuid,
        String worldName,
        int markerX,
        int markerY,
        int markerZ,
        String rawName,
        LandmarkVisibility visibility
    ) {
        return createPlayerLandmark(
            ownerUuid,
            worldName,
            markerX,
            markerY,
            markerZ,
            rawName,
            visibility,
            null
        );
    }

    public LandmarkMutationResult createPlayerLandmark(
        UUID ownerUuid,
        String worldName,
        int markerX,
        int markerY,
        int markerZ,
        String rawName,
        LandmarkVisibility visibility,
        String description
    ) {
        if (repository.findByMarkerLocation(worldName, markerX, markerY, markerZ).isPresent()) {
            return LandmarkMutationResult.status(LandmarkMutationStatus.MARKER_OCCUPIED);
        }

        LandmarkValidationResult validation = validationService.validateForCreate(ownerUuid, rawName, visibility);
        if (validation.status() != LandmarkValidationStatus.VALID) {
            return LandmarkMutationResult.validationFailure(validation);
        }

        Instant now = Instant.now();
        Landmark landmark = Landmark.newLandmark(
            ownerUuid,
            worldName,
            markerX + 0.5D,
            markerY,
            markerZ + 0.5D,
            rawName.trim(),
            validation.normalizedName().orElseThrow(),
            visibility,
            worldName,
            markerX,
            markerY,
            markerZ,
            now,
            now,
            description
        );
        try {
            return LandmarkMutationResult.success(LandmarkMutationStatus.CREATED, repository.create(landmark));
        } catch (DuplicateLandmarkException exception) {
            if (exception.getMessage() != null && exception.getMessage().contains("marker block")) {
                return LandmarkMutationResult.status(LandmarkMutationStatus.MARKER_OCCUPIED);
            }
            return LandmarkMutationResult.validationFailure(duplicateValidationFor(visibility));
        }
    }

    public LandmarkPage listAccessible(UUID ownerUuid, int requestedPage) {
        List<Landmark> all = new ArrayList<>(repository.listPublicLandmarks());
        all.addAll(repository.listOwnerLandmarks(ownerUuid).stream()
            .filter(landmark -> landmark.visibility() == LandmarkVisibility.PRIVATE)
            .toList());
        all.sort(Comparator.comparing(Landmark::normalizedName));

        int pageSize = validationService.rules().listPageSize();
        int totalEntries = all.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalEntries / pageSize));
        int page = Math.min(Math.max(requestedPage, 1), totalPages);
        int fromIndex = Math.min((page - 1) * pageSize, totalEntries);
        int toIndex = Math.min(fromIndex + pageSize, totalEntries);

        return new LandmarkPage(all.subList(fromIndex, toIndex), page, totalPages, totalEntries);
    }

    public Optional<Landmark> findAccessible(UUID ownerUuid, String normalizedName) {
        return repository.findPrivateByOwnerAndNormalizedName(ownerUuid, normalizedName)
            .or(() -> repository.findPublicByNormalizedName(normalizedName));
    }

    public Optional<Landmark> findAccessibleById(UUID ownerUuid, long landmarkId) {
        return repository.findById(landmarkId)
            .filter(landmark -> landmark.visibility() == LandmarkVisibility.PUBLIC || landmark.ownerUuid().equals(ownerUuid));
    }

    public Optional<Landmark> findOwn(UUID ownerUuid, String normalizedName) {
        Optional<Landmark> privateLandmark = repository.findPrivateByOwnerAndNormalizedName(ownerUuid, normalizedName);
        if (privateLandmark.isPresent()) {
            return privateLandmark;
        }

        return repository.findPublicByNormalizedName(normalizedName)
            .filter(landmark -> landmark.ownerUuid().equals(ownerUuid));
    }

    public LandmarkMutationResult removeOwn(UUID ownerUuid, String normalizedName) {
        Optional<Landmark> existing = findOwn(ownerUuid, normalizedName);
        if (existing.isEmpty()) {
            return LandmarkMutationResult.status(LandmarkMutationStatus.NOT_FOUND);
        }

        repository.delete(existing.get().requireId());
        return LandmarkMutationResult.success(LandmarkMutationStatus.REMOVED, existing.get());
    }

    public LandmarkMutationResult removeByMarker(String worldName, int x, int y, int z) {
        Optional<Landmark> existing = repository.findByMarkerLocation(worldName, x, y, z);
        if (existing.isEmpty()) {
            return LandmarkMutationResult.status(LandmarkMutationStatus.NOT_FOUND);
        }

        repository.delete(existing.get().requireId());
        return LandmarkMutationResult.success(LandmarkMutationStatus.REMOVED, existing.get());
    }

    public LandmarkMutationResult removeAdmin(String normalizedName) {
        Optional<Landmark> existing = repository.findByExactNormalizedName(normalizedName);
        if (existing.isEmpty()) {
            return LandmarkMutationResult.status(LandmarkMutationStatus.NOT_FOUND);
        }

        repository.delete(existing.get().requireId());
        return LandmarkMutationResult.success(LandmarkMutationStatus.REMOVED, existing.get());
    }

    public LandmarkMutationResult renameOwn(UUID ownerUuid, String currentNormalizedName, String newRawName) {
        Optional<Landmark> existing = findOwn(ownerUuid, currentNormalizedName);
        if (existing.isEmpty()) {
            return LandmarkMutationResult.status(LandmarkMutationStatus.NOT_FOUND);
        }

        Landmark landmark = existing.get();
        LandmarkValidationResult validation = validationService.validateForRename(landmark, newRawName, landmark.visibility());
        if (validation.status() != LandmarkValidationStatus.VALID) {
            return LandmarkMutationResult.validationFailure(validation);
        }

        try {
            Landmark updated = repository.rename(landmark.requireId(), newRawName.trim(), validation.normalizedName().orElseThrow(), Instant.now());
            return LandmarkMutationResult.success(LandmarkMutationStatus.RENAMED, updated);
        } catch (DuplicateLandmarkException exception) {
            return LandmarkMutationResult.validationFailure(duplicateValidationFor(landmark.visibility()));
        }
    }

    public LandmarkMutationResult updatePrivacyOwn(UUID ownerUuid, String normalizedName, LandmarkVisibility targetVisibility) {
        Optional<Landmark> existing = findOwn(ownerUuid, normalizedName);
        if (existing.isEmpty()) {
            return LandmarkMutationResult.status(LandmarkMutationStatus.NOT_FOUND);
        }

        Landmark landmark = existing.get();
        LandmarkValidationResult validation = validationService.validateForVisibilityChange(landmark, targetVisibility);
        if (validation.status() != LandmarkValidationStatus.VALID) {
            return LandmarkMutationResult.validationFailure(validation);
        }

        try {
            Landmark updated = repository.updateVisibility(landmark.requireId(), targetVisibility, Instant.now());
            return LandmarkMutationResult.success(LandmarkMutationStatus.PRIVACY_UPDATED, updated);
        } catch (DuplicateLandmarkException exception) {
            return LandmarkMutationResult.validationFailure(duplicateValidationFor(targetVisibility));
        }
    }

    public List<Landmark> inspect(String normalizedName) {
        return repository.inspectByNormalizedName(normalizedName);
    }

    public List<String> accessibleNames(UUID ownerUuid) {
        List<String> names = new ArrayList<>();
        repository.listPublicLandmarks().forEach(landmark -> names.add(landmark.originalName()));
        repository.listOwnerLandmarks(ownerUuid).stream()
            .filter(landmark -> landmark.visibility() == LandmarkVisibility.PRIVATE)
            .forEach(landmark -> names.add(landmark.originalName()));
        return names.stream().distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    public List<String> ownNames(UUID ownerUuid) {
        return repository.listOwnerLandmarks(ownerUuid).stream()
            .map(Landmark::originalName)
            .distinct()
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
    }

    private LandmarkValidationResult duplicateValidationFor(LandmarkVisibility visibility) {
        return LandmarkValidationResult.invalid(
            visibility == LandmarkVisibility.PUBLIC
                ? LandmarkValidationStatus.DUPLICATE_PUBLIC
                : LandmarkValidationStatus.DUPLICATE_PRIVATE
        );
    }
}
