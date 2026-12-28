package com.github.laxika.magicalvibes.networking;

import java.util.UUID;

public interface SessionManager {

    Connection getConnectionByUserId(UUID userId);

    boolean isInGame(String connectionId);

    void sendToPlayer(UUID playerId, Object message);
}
