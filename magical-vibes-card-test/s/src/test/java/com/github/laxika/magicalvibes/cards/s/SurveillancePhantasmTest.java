package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SurveillancePhantasm.class, Opt.class})
class SurveillancePhantasmTest extends BaseCardTest {

    @Test
    @DisplayName("Can't attack before you've scried or surveilled this turn")
    void cannotAttackWithoutScryOrSurveil() {
        addCreatureReady(player1, new SurveillancePhantasm());

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("Activated ability surveils 1, putting the card into the graveyard if chosen")
    void abilitySurveilsOne() {
        addCreatureReady(player1, new SurveillancePhantasm());
        Card top = new Opt();
        harness.setLibrary(player1, List.of(top, new Opt()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(top);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Can attack after you've surveilled this turn")
    void canAttackAfterSurveil() {
        addCreatureReady(player1, new SurveillancePhantasm());
        harness.setLibrary(player1, List.of(new Opt()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        declareAttackers(List.of(0));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Can attack after you've scried this turn")
    void canAttackAfterScry() {
        addCreatureReady(player1, new SurveillancePhantasm());
        harness.setLibrary(player1, List.of(new Opt(), new Opt()));

        harness.castFromHand(player1, new Opt(), "{U}");
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of()));

        declareAttackers(List.of(0));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("An opponent's scry doesn't let it attack")
    void opponentScryDoesNotCount() {
        addCreatureReady(player1, new SurveillancePhantasm());
        harness.setLibrary(player2, List.of(new Opt(), new Opt()));
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new Opt(), "{U}");
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player2, new InteractionAnswer.ScryOrder(List.of(0), List.of()));
        harness.forceActivePlayer(player1);

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("The scry permission resets at the start of the next turn")
    void scryPermissionResetsNextTurn() {
        harness.setLibrary(player1, List.of(new Opt(), new Opt()));
        harness.castFromHand(player1, new Opt(), "{U}");
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of()));
        assertThat(LibraryHistory.scried(gd.turnHistory(), player1.getId())).isTrue();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.turnHistory().events(LibraryEvent.Scried.class)).isEmpty();
    }
}
