package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.networking.message.GameStateMessage;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.cards.t.TimeWarp;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.JoinGame;
import com.github.laxika.magicalvibes.service.GameViewProjectionFactory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AeonEngine.class, TimeWarp.class})
class AeonEngineTest extends BaseCardTest {

    @Test
    @DisplayName("Enters tapped and reverses the turn order when its ability resolves")
    void entersTappedAndReversesTurnOrderWhenActivated() {
        AeonEngine card = new AeonEngine();
        harness.castFromHand(player1, card, "{5}");
        harness.passBothPriorities();

        Permanent engine = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(engine.isTapped()).isTrue();

        List<UUID> originalOrder = List.copyOf(gd.orderedPlayerIds);
        engine.untap();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.orderedPlayerIds).containsExactly(originalOrder.get(1), originalOrder.get(0));
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
    }

    @Test
    @DisplayName("Cannot be activated while tapped")
    void tappedEngineCannotPayItsActivationCost() {
        Permanent engine = harness.enterBattlefieldAndReturn(player1, new AeonEngine());
        List<UUID> originalOrder = List.copyOf(gd.orderedPlayerIds);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(engine.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(engine);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.orderedPlayerIds).containsExactlyElementsOf(originalOrder);
    }

    @Test
    @DisplayName("Is exiled as a cost, while the turn order reverses only on resolution")
    void exileIsPaidImmediatelyButReversalWaitsForResolution() {
        AeonEngine card = new AeonEngine();
        harness.addToBattlefield(player1, card);
        List<UUID> originalOrder = List.copyOf(gd.orderedPlayerIds);
        UUID activePlayer = gd.activePlayerId;

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.orderedPlayerIds).containsExactlyElementsOf(originalOrder);

        harness.passBothPriorities();

        assertThat(gd.orderedPlayerIds).containsExactly(originalOrder.get(1), originalOrder.get(0));
        assertThat(gd.activePlayerId).isEqualTo(activePlayer);
    }

    @Test
    @DisplayName("Reversing the turn order a second time restores the original order")
    void reversingTwiceRestoresOriginalOrder() {
        harness.addToBattlefield(player1, new AeonEngine());
        harness.addToBattlefield(player1, new AeonEngine());
        List<UUID> originalOrder = List.copyOf(gd.orderedPlayerIds);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.orderedPlayerIds).containsExactlyElementsOf(originalOrder);
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Reversal during an extra turn continues from the last player who took a normal turn")
    void reversalDuringOpponentsExtraTurnResumesAfterLastNormalTurnPlayer() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player2, new AeonEngine());
        harness.setHand(player1, List.of(new TimeWarp()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castSorcery(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntil(TurnStep.UPKEEP);
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(gd.currentTurnIsExtraTurn).isTrue();

        harness.activateAbility(player2, 0, 0, null, null);
        harness.passBothPriorities();
        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntil(TurnStep.UPKEEP);

        assertThat(gd.currentTurnIsExtraTurn).isFalse();
        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
    }

    @Test
    @CardUsed(AeonEngine.class)
    @DisplayName("Reverses the order of all three players in a three-player game")
    void reversesThreePlayerOrder() {
        Player player3 = harness.addOpponent("Charlie");
        harness.addToBattlefield(player1, new AeonEngine());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        if (!gd.stack.isEmpty()) {
            harness.passPriority(player3);
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.orderedPlayerIds).containsExactly(player3.getId(), player2.getId(), player1.getId());
    }

    @Test
    @CardUsed(AeonEngine.class)
    @DisplayName("Each player keeps their own name and life total in the game view after the turn order reverses")
    void gameViewKeepsNamesAlignedWithPlayersAfterReversal() {
        harness.setLife(player1, 17);
        harness.setLife(player2, 9);
        harness.addToBattlefield(player1, new AeonEngine());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        JoinGame view = GameTestEngineContext.get().getBean(GameViewProjectionFactory.class)
                .getJoinGame(gd, player1.getId());
        int player1Index = view.playerIds().indexOf(player1.getId());
        int player2Index = view.playerIds().indexOf(player2.getId());
        assertThat(view.lifeTotals().get(player1Index)).isEqualTo(17);
        assertThat(view.lifeTotals().get(player2Index)).isEqualTo(9);
        assertThat(view.playerNames().get(player1Index)).isEqualTo(gd.playerIdToName.get(player1.getId()));
        assertThat(view.playerNames().get(player2Index)).isEqualTo(gd.playerIdToName.get(player2.getId()));
    }

    @Test
    @DisplayName("A state update after the turn order reverses lists every player where the game was joined with them")
    void stateUpdatesKeepTheSeatsOfJoinGame() {
        harness.setLife(player1, 17);
        harness.setLife(player2, 9);
        harness.addToBattlefield(player1, new AeonEngine());
        harness.addToBattlefield(player1, new TimeWarp());
        GameViewProjectionFactory views = GameTestEngineContext.get().getBean(GameViewProjectionFactory.class);
        JoinGame joined = views.getJoinGame(gd, player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        GameStateMessage update = views.createGameStateMessages(gd, List.of(), List.of(player2.getId()))
                .get(player2.getId());
        int player1Index = joined.playerIds().indexOf(player1.getId());
        int player2Index = joined.playerIds().indexOf(player2.getId());
        assertThat(update.lifeTotals().get(player1Index)).isEqualTo(17);
        assertThat(update.lifeTotals().get(player2Index)).isEqualTo(9);
        assertThat(update.battlefields().get(player1Index)).hasSize(1);
        assertThat(update.battlefields().get(player2Index)).isEmpty();
        assertThat(update.deckSizes().get(player1Index)).isEqualTo(gd.playerDecks.get(player1.getId()).size());
        assertThat(views.getJoinGame(gd, player2.getId()).playerIds()).isEqualTo(joined.playerIds());
    }
}
