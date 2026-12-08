package com.github.laxika.magicalvibes.handler;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.networking.Connection;
import com.github.laxika.magicalvibes.networking.message.ErrorMessage;
import com.github.laxika.magicalvibes.networking.message.PassPriorityRequest;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.websocket.WebSocketSessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

/**
 * How {@link GameMessageHandler} answers a game action that failed: a {@link GameActionException} is rendered for the
 * player who sent the action, so it names a face-down permanent that player may look at (CR 708.5, 708.6) and nobody
 * else's; any other exception is sent as its message.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("A failed game action's error message")
class GameActionErrorMessageTest {

    @Mock private GameService games;
    @Mock private GameRegistry registry;
    @Mock private WebSocketSessionManager sessions;
    @Mock private Connection connection;
    @InjectMocks private GameMessageHandler handler;

    private final UUID opponentId = UUID.randomUUID();
    private Player sender;
    private GameData game;
    private GameText reason;

    @BeforeEach
    void setUp() {
        sender = new Player(UUID.randomUUID(), "Sender");
        game = new GameData(UUID.randomUUID(), "Game", sender.getId(), sender.getUsername());
        lenient().when(connection.getId()).thenReturn("connection");
        lenient().when(connection.isOpen()).thenReturn(true);
        lenient().when(sessions.getPlayer("connection")).thenReturn(sender);
        lenient().when(registry.getGameForPlayer(sender.getId())).thenReturn(game);
        Card angel = new Card();
        angel.setName("Exalted Angel");
        reason = GameText.builder()
                .ref(new GameText.ObjectRef(angel, "a face-down permanent", Set.of(sender.getId())))
                .text(" can't be the target of this ability.")
                .build();
    }

    @Test
    @DisplayName("Names a face-down permanent to the sender who may look at it")
    void renderedForSenderWhoMayLook() throws Exception {
        doThrow(new GameActionException(reason)).when(games).passPriority(game, sender);

        handler.handlePassPriority(connection, new PassPriorityRequest());

        verify(connection).sendMessage(new ErrorMessage("Exalted Angel can't be the target of this ability."));
    }

    @Test
    @DisplayName("Keeps a face-down permanent masked from a sender who may not look at it")
    void maskedForSenderWhoMayNotLook() throws Exception {
        Card angel = new Card();
        angel.setName("Exalted Angel");
        GameText opponentsAngel = GameText.builder()
                .ref(new GameText.ObjectRef(angel, Permanent.FACE_DOWN_PERMANENT, Set.of(opponentId)))
                .text(" can't be the target of this ability.")
                .build();
        doThrow(new GameActionException(opponentsAngel)).when(games).passPriority(game, sender);

        handler.handlePassPriority(connection, new PassPriorityRequest());

        verify(connection).sendMessage(
                new ErrorMessage("a face-down permanent can't be the target of this ability."));
    }

    @Test
    @DisplayName("The exception's own message is the public rendering")
    void exceptionMessageIsPublic() {
        assertThat(new GameActionException(reason).getMessage())
                .isEqualTo("a face-down permanent can't be the target of this ability.");
    }

    @Test
    @DisplayName("Any other exception is sent as its message")
    void otherExceptionIsSentAsItsMessage() throws Exception {
        doThrow(new IllegalStateException("Not your priority")).when(games).passPriority(game, sender);

        handler.handlePassPriority(connection, new PassPriorityRequest());

        verify(connection).sendMessage(new ErrorMessage("Not your priority"));
    }
}
