package com.pathguide.navigation.session;

import com.pathguide.navigation.target.NavigationTarget;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;

public record NavigationSession(
    UUID playerId,
    OptionalLong landmarkId,
    String landmarkName,
    String targetWorldName,
    double targetX,
    double targetY,
    double targetZ,
    NavigationSessionSource source,
    boolean allowCrossWorldTracking
) {

    public NavigationSession {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(landmarkId, "landmarkId");
        Objects.requireNonNull(landmarkName, "landmarkName");
        Objects.requireNonNull(targetWorldName, "targetWorldName");
        Objects.requireNonNull(source, "source");
    }

    public static NavigationSession from(
        UUID playerId,
        NavigationTarget target,
        NavigationSessionSource source,
        boolean allowCrossWorldTracking
    ) {
        return new NavigationSession(
            playerId,
            target.landmarkId(),
            target.displayName(),
            target.worldName(),
            target.x(),
            target.y(),
            target.z(),
            source,
            allowCrossWorldTracking
        );
    }
}
