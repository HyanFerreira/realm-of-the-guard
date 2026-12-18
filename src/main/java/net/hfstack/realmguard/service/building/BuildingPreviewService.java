package net.hfstack.realmguard.service.building;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BuildingPreviewService {
    public static final long CONFIRMATION_WINDOW_TICKS = 600L;
    private static final Map<UUID, BuildingScanCandidate> PREVIEWS = new ConcurrentHashMap<>();

    public void remember(UUID playerId, BuildingScanCandidate candidate) {
        PREVIEWS.put(playerId, candidate);
    }

    public Optional<BuildingScanCandidate> consume(UUID playerId, long gameTime) {
        BuildingScanCandidate candidate = PREVIEWS.remove(playerId);
        if (candidate == null || candidate.expiresAtGameTime() < gameTime) {
            return Optional.empty();
        }
        return Optional.of(candidate);
    }

    public boolean cancel(UUID playerId) {
        return PREVIEWS.remove(playerId) != null;
    }
}
