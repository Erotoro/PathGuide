package com.pathguide.navigation.session;

import static org.assertj.core.api.Assertions.assertThat;

import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import com.pathguide.navigation.target.CoordinateNavigationTarget;
import com.pathguide.navigation.target.LandmarkNavigationTarget;
import java.time.Instant;
import java.util.OptionalLong;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NavigationSessionManagerTest {

    @Test
    void startReplacesExistingSessionForPlayer() {
        NavigationSessionManager manager = new NavigationSessionManager();
        UUID playerId = UUID.randomUUID();
        NavigationSession first = NavigationSession.from(
            playerId,
            new LandmarkNavigationTarget(landmark(1L, "alpha")),
            NavigationSessionSource.LANDMARK,
            false
        );
        NavigationSession second = NavigationSession.from(
            playerId,
            new LandmarkNavigationTarget(landmark(2L, "beta")),
            NavigationSessionSource.LANDMARK,
            false
        );

        manager.start(first);
        manager.start(second);

        assertThat(manager.get(playerId)).contains(second);
        assertThat(manager.activeSessions()).hasSize(1);
    }

    @Test
    void stopRemovesSession() {
        NavigationSessionManager manager = new NavigationSessionManager();
        UUID playerId = UUID.randomUUID();
        NavigationSession session = NavigationSession.from(
            playerId,
            new LandmarkNavigationTarget(landmark(1L, "alpha")),
            NavigationSessionSource.LANDMARK,
            false
        );
        manager.start(session);

        assertThat(manager.stop(playerId)).contains(session);
        assertThat(manager.get(playerId)).isEmpty();
    }

    @Test
    void coordinateSessionHasNoLandmarkId() {
        UUID playerId = UUID.randomUUID();

        NavigationSession session = NavigationSession.from(
            playerId,
            new CoordinateNavigationTarget("world", 1420.75D, 64.0D, -320.25D, "(1420, -321)"),
            NavigationSessionSource.GOTO,
            false
        );

        assertThat(session.landmarkId()).isEmpty();
        assertThat(session.landmarkName()).isEqualTo("(1420, -321)");
        assertThat(session.targetWorldName()).isEqualTo("world");
        assertThat(session.source()).isEqualTo(NavigationSessionSource.GOTO);
    }

    private Landmark landmark(long id, String normalizedName) {
        Instant now = Instant.now();
        return new Landmark(
            OptionalLong.of(id),
            UUID.randomUUID(),
            "world",
            10.0D,
            64.0D,
            10.0D,
            normalizedName,
            normalizedName,
            LandmarkVisibility.PUBLIC,
            "world",
            10,
            64,
            10,
            now,
            now
        );
    }
}
