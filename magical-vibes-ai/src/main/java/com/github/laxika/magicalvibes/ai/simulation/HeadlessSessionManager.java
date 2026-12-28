package com.github.laxika.magicalvibes.ai.simulation;

import com.github.laxika.magicalvibes.networking.Connection;
import com.github.laxika.magicalvibes.networking.SessionManager;

import java.util.UUID;

/**
 * Empty connection-state port for headless simulation.
 *
 * <p>Outbound methods fail immediately: simulation event batches are suppressed before subscriber
 * dispatch, so reaching either method is an architecture violation rather than harmless output.
 */
public final class HeadlessSessionManager implements SessionManager {

    @Override
    public Connection getConnectionByUserId(UUID userId) {
        return null;
    }

    @Override
    public boolean isInGame(String connectionId) {
        return false;
    }

    @Override
    public void sendToPlayer(UUID playerId, Object message) {
        throw new IllegalStateException("Headless simulation attempted transport output");
    }
}
