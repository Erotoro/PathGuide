package com.pathguide.listener;

import com.pathguide.navigation.service.DeathLocationService;
import java.util.Objects;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

public final class DeathLocationListener implements Listener {

    private final DeathLocationService deathLocationService;

    public DeathLocationListener(DeathLocationService deathLocationService) {
        this.deathLocationService = Objects.requireNonNull(deathLocationService, "deathLocationService");
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        deathLocationService.recordDeath(event.getPlayer().getUniqueId(), event.getPlayer().getLocation());
    }
}
