package com.pathguide.listener;

import com.pathguide.navigation.model.NavigationStopReason;
import com.pathguide.navigation.service.NavigationService;
import java.util.Objects;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class NavigationPlayerListener implements Listener {

    private final NavigationService navigationService;

    public NavigationPlayerListener(NavigationService navigationService) {
        this.navigationService = Objects.requireNonNull(navigationService, "navigationService");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        navigationService.stopNavigation(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        if (!navigationService.hasActiveSession(event.getPlayer().getUniqueId())) {
            return;
        }

        navigationService.getSession(event.getPlayer().getUniqueId()).ifPresent(session -> {
            if (!session.allowCrossWorldTracking() && !event.getPlayer().getWorld().getName().equals(session.targetWorldName())) {
                navigationService.stopNavigation(event.getPlayer(), NavigationStopReason.TARGET_IN_ANOTHER_WORLD, true);
            }
        });
    }
}
