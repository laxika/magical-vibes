package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.networking.message.GameStateMessage;
import com.github.laxika.magicalvibes.networking.message.JoinGame;
import com.github.laxika.magicalvibes.networking.message.JoinGameMessage;
import com.github.laxika.magicalvibes.networking.model.MessageType;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Builds a complete current-state projection for join and reconnect workflows.
 *
 * <p>This is deliberately a read-side command, not a fake mutation event and not historical
 * replay. The returned view is derived from the authoritative state while holding its monitor.
 */
@Service
@RequiredArgsConstructor
public class GameResyncProjectionService {

    private final GameViewProjectionFactory projectionFactory;
    private final GameMessageTransport transport;
    private final GameMutationCoordinator mutationCoordinator;

    public JoinGame currentState(GameData gameData, UUID playerId) {
        gameData.session.lock.lock();
        try { return activeCurrentState(gameData.session.active(), playerId); }
        finally { gameData.session.lock.unlock(); }
    }

    private JoinGame activeCurrentState(GameData gameData, UUID playerId) {
        return mutationCoordinator.observe(
                gameData, () -> projectionFactory.getJoinGame(gameData, playerId));
    }

    /**
     * Sends {@code playerId} the game as it is: as a {@code messageType}, which describes the whole board, and then as a
     * game state message, which adds what the player can do now, such as the cards they can play.
     */
    public void sendCurrentState(GameData gameData, UUID playerId, MessageType messageType) {
        gameData.session.lock.lock();
        try { sendActiveCurrentState(gameData.session.active(), playerId, messageType); }
        finally { gameData.session.lock.unlock(); }
    }

    private void sendActiveCurrentState(GameData gameData, UUID playerId, MessageType messageType) {
        mutationCoordinator.observe(
                gameData,
                () -> new CurrentState(projectionFactory.getJoinGame(gameData, playerId),
                        projectionFactory.createGameStateMessages(gameData, List.of(), Set.of(playerId)).get(playerId)),
                state -> {
                    JoinGame current = state.game();
                    transport.sendToPlayer(playerId, new JoinGameMessage(messageType, current));
                    if (gameData.session.context().activationEpoch() > 0) {
                        transport.sendToPlayer(playerId, new com.github.laxika.magicalvibes.networking.message.ActiveGameChangedMessage(
                                gameData.session.context(), gameData.session.depth(), current));
                    }
                    if (state.message() != null) {
                        transport.sendToPlayer(playerId, state.message());
                    }
                });
    }

    /** One player's view of a game in both its forms, read at the same moment. */
    private record CurrentState(JoinGame game, GameStateMessage message) {
    }
}
