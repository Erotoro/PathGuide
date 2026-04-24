package com.pathguide.navigation.session;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class NavigationSessionManager {

    private final Map<UUID, NavigationSession> sessions = new ConcurrentHashMap<>();

    public void start(NavigationSession session) {
        sessions.put(session.playerId(), session);
    }

    public Optional<NavigationSession> get(UUID playerId) {
        return Optional.ofNullable(sessions.get(playerId));
    }

    public Optional<NavigationSession> stop(UUID playerId) {
        return Optional.ofNullable(sessions.remove(playerId));
    }

    public boolean hasActiveSession(UUID playerId) {
        return sessions.containsKey(playerId);
    }

    public Collection<NavigationSession> activeSessions() {
        return sessions.values();
    }

    public void clear() {
        sessions.clear();
    }
}
