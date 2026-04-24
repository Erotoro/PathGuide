package com.pathguide.navigation.service;

import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.name.LandmarkNameNormalizer;
import com.pathguide.lang.LocalizationService;
import com.pathguide.navigation.config.NavigationConfig;
import com.pathguide.navigation.format.DirectionFormatter;
import com.pathguide.navigation.format.DistanceFormatter;
import com.pathguide.navigation.model.NavigationStartResult;
import com.pathguide.navigation.model.NavigationStopReason;
import com.pathguide.navigation.session.NavigationSession;
import com.pathguide.navigation.session.NavigationSessionSource;
import com.pathguide.navigation.session.NavigationSessionManager;
import com.pathguide.navigation.target.CoordinateNavigationTarget;
import com.pathguide.navigation.target.LandmarkNavigationTarget;
import com.pathguide.navigation.target.NavigationTarget;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class NavigationService {

    private final DatabaseLandmarkRepository repository;
    private final LandmarkLookupService lookupService;
    private final LandmarkNameNormalizer nameNormalizer;
    private final LocalizationService localizationService;
    private final NavigationSessionManager sessionManager;
    private final NavigationConfig navigationConfig;
    private final DirectionFormatter directionFormatter;
    private final DistanceFormatter distanceFormatter;
    private final ActionBarService actionBarService;
    private final DeathLocationService deathLocationService;

    public NavigationService(
        DatabaseLandmarkRepository repository,
        LandmarkLookupService lookupService,
        LandmarkNameNormalizer nameNormalizer,
        LocalizationService localizationService,
        NavigationSessionManager sessionManager,
        NavigationConfig navigationConfig,
        DirectionFormatter directionFormatter,
        DistanceFormatter distanceFormatter,
        ActionBarService actionBarService,
        DeathLocationService deathLocationService
    ) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.lookupService = Objects.requireNonNull(lookupService, "lookupService");
        this.nameNormalizer = Objects.requireNonNull(nameNormalizer, "nameNormalizer");
        this.localizationService = Objects.requireNonNull(localizationService, "localizationService");
        this.sessionManager = Objects.requireNonNull(sessionManager, "sessionManager");
        this.navigationConfig = Objects.requireNonNull(navigationConfig, "navigationConfig");
        this.directionFormatter = Objects.requireNonNull(directionFormatter, "directionFormatter");
        this.distanceFormatter = Objects.requireNonNull(distanceFormatter, "distanceFormatter");
        this.actionBarService = Objects.requireNonNull(actionBarService, "actionBarService");
        this.deathLocationService = Objects.requireNonNull(deathLocationService, "deathLocationService");
    }

    public NavigationStartResult startNavigation(Player player, String rawName) {
        String normalizedName = nameNormalizer.normalizeForLookup(rawName);
        Optional<Landmark> landmark = lookupService.findNavigableLandmark(player.getUniqueId(), normalizedName);
        if (landmark.isEmpty()) {
            localizationService.send(player, "navigation.not-found", Map.of("name", rawName));
            return NavigationStartResult.NOT_FOUND;
        }

        return startNavigation(player, landmark.get());
    }

    public NavigationStartResult startNavigation(Player player, Landmark target) {
        return startNavigation(
            player,
            new LandmarkNavigationTarget(target),
            "navigation.started",
            NavigationSessionSource.LANDMARK,
            false,
            false
        );
    }

    public NavigationStartResult startNavigationToCoordinates(Player player, double x, double z, String displayName) {
        return startNavigationToCoordinates(
            player,
            player.getWorld().getName(),
            x,
            64.0D,
            z,
            displayName,
            "path-goto-started",
            NavigationSessionSource.GOTO,
            false,
            false
        );
    }

    public NavigationStartResult startNavigationToDeath(
        Player player,
        String worldName,
        double x,
        double y,
        double z,
        String displayName
    ) {
        return startNavigationToCoordinates(
            player,
            worldName,
            x,
            y,
            z,
            displayName,
            "path-death-started",
            NavigationSessionSource.DEATH,
            true,
            true
        );
    }

    private NavigationStartResult startNavigationToCoordinates(
        Player player,
        String worldName,
        double x,
        double y,
        double z,
        String displayName,
        String startedMessageKey,
        NavigationSessionSource source,
        boolean allowCrossWorldTracking,
        boolean notifyCrossWorld
    ) {
        NavigationTarget target = new CoordinateNavigationTarget(worldName, x, y, z, displayName);
        return startNavigation(player, target, startedMessageKey, source, allowCrossWorldTracking, notifyCrossWorld);
    }

    private NavigationStartResult startNavigation(
        Player player,
        NavigationTarget target,
        String startedMessageKey,
        NavigationSessionSource source,
        boolean allowCrossWorldTracking,
        boolean notifyCrossWorld
    ) {
        if (!allowCrossWorldTracking && !player.getWorld().getName().equals(target.worldName())) {
            localizationService.send(player, "navigation.target-other-world", Map.of(
                "name", target.displayName(),
                "world", target.worldName()
            ));
            return NavigationStartResult.TARGET_IN_ANOTHER_WORLD;
        }
        if (allowCrossWorldTracking && notifyCrossWorld && !player.getWorld().getName().equals(target.worldName())) {
            localizationService.send(player, "path-death-other-world", Map.of("world", target.worldName()));
        }

        NavigationSession session = NavigationSession.from(player.getUniqueId(), target, source, allowCrossWorldTracking);
        sessionManager.start(session);
        localizationService.send(player, startedMessageKey, Map.of("name", target.displayName()));
        updateActiveNavigation(player);
        return NavigationStartResult.STARTED;
    }

    public boolean stopNavigation(Player player, NavigationStopReason reason, boolean notifyPlayer) {
        Optional<NavigationSession> removed = sessionManager.stop(player.getUniqueId());
        if (removed.isEmpty()) {
            if (notifyPlayer && reason == NavigationStopReason.MANUAL) {
                localizationService.send(player, "navigation.no-active");
            }
            return false;
        }

        clearCompass(player);
        if (reason == NavigationStopReason.ARRIVED && removed.get().source() == NavigationSessionSource.DEATH) {
            deathLocationService.clear(player.getUniqueId());
        }
        if (notifyPlayer && reason.messageKey() != null) {
            localizationService.send(player, reason.messageKey(), Map.of("name", removed.get().landmarkName()));
        }
        return true;
    }

    public void stopNavigation(UUID playerId) {
        sessionManager.stop(playerId);
    }

    public boolean hasActiveSession(UUID playerId) {
        return sessionManager.hasActiveSession(playerId);
    }

    public Optional<NavigationSession> getSession(UUID playerId) {
        return sessionManager.get(playerId);
    }

    public void updateActiveNavigation(Player player) {
        Optional<NavigationSession> optionalSession = sessionManager.get(player.getUniqueId());
        if (optionalSession.isEmpty()) {
            return;
        }

        NavigationSession session = optionalSession.get();
        if (!player.getWorld().getName().equals(session.targetWorldName()) && !session.allowCrossWorldTracking()) {
            stopNavigation(player, NavigationStopReason.TARGET_IN_ANOTHER_WORLD, true);
            return;
        }
        if (!player.getWorld().getName().equals(session.targetWorldName()) && session.allowCrossWorldTracking()) {
            return;
        }

        if (session.landmarkId().isPresent()) {
            Optional<Landmark> target = repository.findById(session.landmarkId().getAsLong());
            if (target.isEmpty()) {
                stopNavigation(player, NavigationStopReason.LANDMARK_REMOVED, true);
                return;
            }
        }

        Location playerLocation = player.getLocation();
        double distance = isHorizontalDistanceSession(session)
            ? horizontalDistance(playerLocation.getX(), playerLocation.getZ(), session.targetX(), session.targetZ())
            : playerLocation.distance(new Location(
                player.getWorld(),
                session.targetX(),
                session.targetY(),
                session.targetZ()
            ));
        if (distance <= navigationConfig.arrivalRadiusBlocks()) {
            stopNavigation(player, NavigationStopReason.ARRIVED, true);
            return;
        }

        if (navigationConfig.compassEnabled()) {
            player.setCompassTarget(new Location(player.getWorld(), session.targetX(), session.targetY(), session.targetZ()));
        }

        if (navigationConfig.actionBarEnabled()) {
            double deltaX = session.targetX() - playerLocation.getX();
            double deltaZ = session.targetZ() - playerLocation.getZ();
            actionBarService.send(player, localizationService.component(player, "navigation.action-bar", Map.of(
                "arrow", directionFormatter.formatArrow(playerLocation.getYaw(), deltaX, deltaZ),
                "name", session.landmarkName(),
                "distance", distanceFormatter.formatBlocks(distance)
            ), false));
        }
    }

    public void clearAllSessions() {
        sessionManager.clear();
    }

    public List<NavigationSession> getSessionManagerSnapshot() {
        return List.copyOf(sessionManager.activeSessions());
    }

    private boolean isHorizontalDistanceSession(NavigationSession session) {
        return session.source() == NavigationSessionSource.GOTO || session.source() == NavigationSessionSource.DEATH;
    }

    private double horizontalDistance(double playerX, double playerZ, double targetX, double targetZ) {
        double deltaX = playerX - targetX;
        double deltaZ = playerZ - targetZ;
        return Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
    }

    private void clearCompass(Player player) {
        World world = player.getWorld();
        Location resetTarget = player.getLocation();
        if (world != null) {
            player.setCompassTarget(resetTarget);
        }
    }
}
