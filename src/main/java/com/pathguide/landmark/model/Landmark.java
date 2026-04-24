package com.pathguide.landmark.model;

import java.time.Instant;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;

public record Landmark(
    OptionalLong id,
    UUID ownerUuid,
    String worldName,
    double x,
    double y,
    double z,
    String originalName,
    String normalizedName,
    LandmarkVisibility visibility,
    String markerWorld,
    int markerX,
    int markerY,
    int markerZ,
    Instant createdAt,
    Instant updatedAt,
    String description
) {

    public Landmark {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(ownerUuid, "ownerUuid");
        worldName = requireText(worldName, "worldName");
        originalName = requireText(originalName, "originalName");
        normalizedName = requireText(normalizedName, "normalizedName");
        Objects.requireNonNull(visibility, "visibility");
        markerWorld = requireText(markerWorld, "markerWorld");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public Landmark(
        OptionalLong id,
        UUID ownerUuid,
        String worldName,
        double x,
        double y,
        double z,
        String originalName,
        String normalizedName,
        LandmarkVisibility visibility,
        String markerWorld,
        int markerX,
        int markerY,
        int markerZ,
        Instant createdAt,
        Instant updatedAt
    ) {
        this(
            id,
            ownerUuid,
            worldName,
            x,
            y,
            z,
            originalName,
            normalizedName,
            visibility,
            markerWorld,
            markerX,
            markerY,
            markerZ,
            createdAt,
            updatedAt,
            null
        );
    }

    public static Landmark newLandmark(
        UUID ownerUuid,
        String worldName,
        double x,
        double y,
        double z,
        String originalName,
        String normalizedName,
        LandmarkVisibility visibility,
        String markerWorld,
        int markerX,
        int markerY,
        int markerZ,
        Instant createdAt,
        Instant updatedAt
    ) {
        return newLandmark(
            ownerUuid,
            worldName,
            x,
            y,
            z,
            originalName,
            normalizedName,
            visibility,
            markerWorld,
            markerX,
            markerY,
            markerZ,
            createdAt,
            updatedAt,
            null
        );
    }

    public static Landmark newLandmark(
        UUID ownerUuid,
        String worldName,
        double x,
        double y,
        double z,
        String originalName,
        String normalizedName,
        LandmarkVisibility visibility,
        String markerWorld,
        int markerX,
        int markerY,
        int markerZ,
        Instant createdAt,
        Instant updatedAt,
        String description
    ) {
        return new Landmark(
            OptionalLong.empty(),
            ownerUuid,
            worldName,
            x,
            y,
            z,
            originalName,
            normalizedName,
            visibility,
            markerWorld,
            markerX,
            markerY,
            markerZ,
            createdAt,
            updatedAt,
            description
        );
    }

    public Landmark withId(long id) {
        return new Landmark(
            OptionalLong.of(id),
            ownerUuid,
            worldName,
            x,
            y,
            z,
            originalName,
            normalizedName,
            visibility,
            markerWorld,
            markerX,
            markerY,
            markerZ,
            createdAt,
            updatedAt,
            description
        );
    }

    public long requireId() {
        if (id.isEmpty()) {
            throw new IllegalStateException("Landmark does not have a persistent id yet.");
        }

        return id.getAsLong();
    }

    private static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName);
        if (value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " cannot be blank.");
        }

        return value;
    }
}
