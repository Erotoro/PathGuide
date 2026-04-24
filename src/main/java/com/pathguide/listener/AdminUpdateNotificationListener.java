package com.pathguide.listener;

import com.pathguide.lang.LocalizationService;
import com.pathguide.update.UpdateCheckResult;
import com.pathguide.update.UpdateService;
import com.pathguide.update.UpdateStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class AdminUpdateNotificationListener implements Listener {

    private static final long NOTIFICATION_COOLDOWN_HOURS = 12L;

    private final boolean notificationsEnabled;
    private final UpdateService updateService;
    private final LocalizationService localizationService;
    private final ConcurrentMap<UUID, Instant> lastNotificationByPlayer;

    public AdminUpdateNotificationListener(
        boolean notificationsEnabled,
        UpdateService updateService,
        LocalizationService localizationService
    ) {
        this.notificationsEnabled = notificationsEnabled;
        this.updateService = Objects.requireNonNull(updateService, "updateService");
        this.localizationService = Objects.requireNonNull(localizationService, "localizationService");
        this.lastNotificationByPlayer = new ConcurrentHashMap<>();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!notificationsEnabled) {
            return;
        }
        if (!event.getPlayer().hasPermission("pathguide.admin.update")) {
            return;
        }

        UpdateCheckResult result = updateService.getCachedResult();
        if (result.status() != UpdateStatus.UPDATE_AVAILABLE || result.latestVersion().isEmpty()) {
            return;
        }

        Instant now = Instant.now();
        Instant lastNotified = lastNotificationByPlayer.get(event.getPlayer().getUniqueId());
        if (lastNotified != null && Duration.between(lastNotified, now).toHours() < NOTIFICATION_COOLDOWN_HOURS) {
            return;
        }

        lastNotificationByPlayer.put(event.getPlayer().getUniqueId(), now);
        localizationService.send(event.getPlayer(), "update.notification.available", Map.of(
            "current", result.currentVersion(),
            "latest", result.latestVersion().orElse("?"),
            "url", result.releaseUrl().orElse(localizationService.get(event.getPlayer(), "update.no-link"))
        ));
    }
}
