package com.github.laxika.magicalvibes.handler;

import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.Connection;
import com.github.laxika.magicalvibes.networking.message.BeginCastRequest;
import com.github.laxika.magicalvibes.networking.message.ErrorMessage;
import com.github.laxika.magicalvibes.networking.message.ForetellRequest;
import com.github.laxika.magicalvibes.networking.message.PlotRequest;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.websocket.WebSocketSessionManager;
import org.junit.jupiter.api.BeforeEach;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Sends the messages that begin a cast, foretell or plot a card through the message handler, in player one's main phase. */
abstract class BeginCastMessageTestBase extends BaseCardTest {

    private final GameRegistry registry = mock(GameRegistry.class);
    private final WebSocketSessionManager sessions = mock(WebSocketSessionManager.class);
    protected final Connection connection = mock(Connection.class);
    private GameMessageHandler handler;

    @BeforeEach
    void playerOnesMainPhase() {
        handler = new GameMessageHandler(null, harness.getGameService(), null, null, null, registry, sessions,
                null, null, null, null, null, null, null, null);
        when(registry.getGameForPlayer(any())).thenReturn(gd);
        when(connection.getId()).thenReturn("connection");
        when(connection.isOpen()).thenReturn(true);
        mainPhaseOf(player1);
    }

    protected void mainPhaseOf(Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    protected void begin(Player sender, BeginCastRequest request) throws Exception {
        when(sessions.getPlayer("connection")).thenReturn(sender);
        handler.handleBeginCast(connection, request);
    }

    protected void click(Player sender, int index) throws Exception {
        begin(sender, BeginCastRequest.fromHand(index));
    }

    protected void foretell(Player sender, int index) throws Exception {
        when(sessions.getPlayer("connection")).thenReturn(sender);
        handler.handleForetell(connection, new ForetellRequest(index));
    }

    protected void plot(Player sender, int index) throws Exception {
        when(sessions.getPlayer("connection")).thenReturn(sender);
        handler.handlePlot(connection, new PlotRequest(index, false));
    }

    protected void plotLibraryTop(Player sender) throws Exception {
        when(sessions.getPlayer("connection")).thenReturn(sender);
        handler.handlePlot(connection, new PlotRequest(0, true));
    }

    protected void assertNoError() throws Exception {
        verify(connection, never()).sendMessage(isA(ErrorMessage.class));
    }

    protected void assertLandPlayed(Player player, String name) throws Exception {
        assertNoError();
        harness.assertOnBattlefield(player, name);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.landsPlayedThisTurn(player.getId())).isEqualTo(1);
        assertThat(gd.getSpellsCastThisTurnCount(player.getId())).isZero();
    }

    /** The hand card at {@code index}, cast for the alternative cost {@code alternativeCostId}. */
    protected static BeginCastRequest forCost(int index, String alternativeCostId) {
        return new BeginCastRequest(index, null, null, null, null, null, null, alternativeCostId, null, null, null, null,
                null, null, null);
    }

    /** The hand card at {@code index}, cast face down. */
    protected static BeginCastRequest faceDown(int index) {
        return new BeginCastRequest(index, null, null, null, null, null, null, null, null, null, null, null, null, null,
                true);
    }
}
