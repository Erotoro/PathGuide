package com.pathguide.navigation.service;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;

public final class DeathLocationService {

    private final Map<UUID, Location> deathLocations = new ConcurrentHashMap<>();

    public void recordDeath(UUID playerId, Location location) {
        deathLocations.put(playerId, location.clone());
    }

    public Optional<Location> get(UUID playerId) {
        Location location = deathLocations.get(playerId);
        if (location == null) {
            return Optional.empty();
        }
        return Optional.of(location.clone());
    }

    public void clear(UUID playerId) {
        deathLocations.remove(playerId);
    }

    public void clearAll() {
        deathLocations.clear();
    }
}
