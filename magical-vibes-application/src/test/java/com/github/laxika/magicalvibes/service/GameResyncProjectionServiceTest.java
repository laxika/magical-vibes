package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.networking.message.GameStateMessage;
import com.github.laxika.magicalvibes.networking.message.JoinGame;
import com.github.laxika.magicalvibes.networking.message.JoinGameMessage;
import com.github.laxika.magicalvibes.networking.model.MessageType;
import com.github.laxika.magicalvibes.service.event.GameEventDispatcher;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GameResyncProjectionServiceTest {

    @Test
    void reconnectProjectionReadsCurrentAuthoritativeStateUnderTheGameMonitor() {
        UUID playerId = UUID.randomUUID();
        GameData gameData = new GameData(UUID.randomUUID(), "resync", playerId, "Player");
        gameData.status = GameStatus.MULLIGAN;
        gameData.playerNeedsToBottom.put(playerId, 2);

        JoinGame currentProjection = mock(JoinGame.class);
        GameViewProjectionFactory factory = mock(GameViewProjectionFactory.class);
        when(factory.getJoinGame(gameData, playerId)).thenAnswer(invocation -> {
            assertThat(Thread.holdsLock(gameData)).isTrue();
            assertThat(gameData.status).isEqualTo(GameStatus.MULLIGAN);
            assertThat(gameData.playerNeedsToBottom).containsEntry(playerId, 2);
            return currentProjection;
        });

        GameResyncProjectionService service =
                new GameResyncProjectionService(
                        factory,
                        mock(GameMessageTransport.class),
                        new GameMutationCoordinator(new GameEventDispatcher(List.of())));

        assertThat(service.currentState(gameData, playerId)).isSameAs(currentProjection);
        assertThat(gameData.domainActionSequence()).isZero();
        assertThat(gameData.domainStateVersion()).isZero();
        assertThat(gameData.domainEventSequence()).isZero();
    }

    @Test
    @DisplayName("A player who comes back is sent the game and then what they can do in it")
    void sendsTheJoinedGameAndThenTheGameState() {
        UUID playerId = UUID.randomUUID();
        GameData gameData = new GameData(UUID.randomUUID(), "resync", playerId, "Player");
        JoinGame joinGame = mock(JoinGame.class);
        GameStateMessage state = mock(GameStateMessage.class);
        GameViewProjectionFactory factory = mock(GameViewProjectionFactory.class);
        when(factory.getJoinGame(gameData, playerId)).thenReturn(joinGame);
        when(factory.createGameStateMessages(gameData, List.of(), Set.of(playerId))).thenReturn(Map.of(playerId, state));
        GameMessageTransport transport = mock(GameMessageTransport.class);

        new GameResyncProjectionService(factory, transport, new GameMutationCoordinator(new GameEventDispatcher(List.of())))
                .sendCurrentState(gameData, playerId, MessageType.GAME_JOINED);

        InOrder inOrder = inOrder(transport);
        inOrder.verify(transport).sendToPlayer(playerId, new JoinGameMessage(MessageType.GAME_JOINED, joinGame));
        inOrder.verify(transport).sendToPlayer(playerId, state);
    }
}
