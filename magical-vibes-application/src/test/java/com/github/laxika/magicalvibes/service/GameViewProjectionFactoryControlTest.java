package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.q.QuenchableFire;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.networking.message.GameStateMessage;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.model.DelayedTriggerPaymentView;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The game state each player is sent while one player controls another (CR 724). For the whole control, the
 * controller is offered the controlled player's plays and sees that player's hand, and the controlled player, whose
 * every decision the controller makes (CR 724.5), is offered nothing. A player controlling themselves controls nobody
 * and is offered their own plays.
 */
@CardUsed({Ornithopter.class, QuenchableFire.class})
@DisplayName("Game state projection under player control")
class GameViewProjectionFactoryControlTest extends BaseCardTest {

    @Test
    @DisplayName("The controller is offered the controlled player's plays and sees that player's hand")
    void controllerIsOfferedTheControlledPlayersPlays() {
        Ornithopter controlledCard = new Ornithopter();
        harness.setHand(player2, List.of(controlledCard));
        harness.setHand(player1, List.of());
        controlPlayer(player1, player2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        GameStateMessage state = stateOf(player1);

        assertThat(state.playableCardIndices()).containsExactly(0);
        assertThat(state.opponentHand()).extracting(CardView::id).containsExactly(controlledCard.getId());
        assertThat(state.mindControlledPlayerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("The controlled player is offered nothing to do, though they still see their own hand")
    void controlledPlayerIsOfferedNothing() {
        Ornithopter controlledCard = new Ornithopter();
        harness.setHand(player2, List.of(controlledCard));
        controlPlayer(player1, player2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        GameStateMessage state = stateOf(player2);

        assertThat(state.hand()).extracting(CardView::id).containsExactly(controlledCard.getId());
        assertThat(state.mindControlledPlayerId()).isEqualTo(player2.getId());
        assertThat(state.playableCardIndices()).isEmpty();
        assertThat(state.potentialPlayableCardIndices()).isEmpty();
        assertThat(state.potentialManaTotal()).isZero();
        assertThat(state.potentialPayableAbilityIndices()).isEmpty();
        assertThat(state.barredAbilityIndices()).isEmpty();
        assertThat(state.playableForetellIndices()).isEmpty();
        assertThat(state.playableGraveyardLandIndices()).isEmpty();
        assertThat(state.playableExileCards()).isEmpty();
        assertThat(state.playableFlashbackIndices()).isEmpty();
        assertThat(state.playableLibraryTopCards()).isEmpty();
        assertThat(state.playableOpponentHandIndices()).isEmpty();
        assertThat(state.delayedTriggerPayments()).isEmpty();
    }

    @Test
    @DisplayName("A player controlling themselves is offered their own plays")
    void selfControlledPlayerIsOfferedTheirOwnPlays() {
        harness.setHand(player1, List.of(new Ornithopter()));
        controlPlayer(player1, player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThat(stateOf(player1).playableCardIndices()).containsExactly(0);
    }

    @Test
    @DisplayName("A player controlling themselves is offered their own delayed-trigger payments")
    void selfControlledPlayerIsOfferedTheirOwnDelayedTriggerPayments() {
        QuenchableFire fire = new QuenchableFire();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(fire));
        harness.addMana(player2, ManaColor.RED, 4);
        harness.castSorcery(player2, 0, player1.getId());
        harness.passBothPriorities();
        controlPlayer(player1, player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThat(stateOf(player1).delayedTriggerPayments())
                .extracting(DelayedTriggerPaymentView::sourceCardId)
                .containsExactly(fire.getId());
    }

    /** {@code controller} controls {@code controlled} (CR 724.1). */
    private void controlPlayer(Player controller, Player controlled) {
        harness.inMutationScope(() -> gd.putFloatingEffect(FloatingContinuousEffect.onPlayer("Mindslaver", null,
                controller.getId(), new ControlPlayerEffect(controller.getId(), false), controlled.getId(),
                Duration.THROUGH_AFFECTED_PLAYERS_NEXT_TURN)));
        assertThat(gd.mindControllerPlayerId()).isEqualTo(controller.getId());
    }

    /** The game state {@code viewer} is sent now. */
    private GameStateMessage stateOf(Player viewer) {
        return GameTestEngineContext.get().getBean(GameViewProjectionFactory.class)
                .createGameStateMessages(gd, List.of(), List.of(viewer.getId())).get(viewer.getId());
    }
}
