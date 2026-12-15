package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ProctorOfPotential.class, GrizzlyBears.class, Opt.class})
class ProctorOfPotentialTest extends BaseCardTest {

    @BeforeEach
    void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Surveils 1 when it enters")
    void surveilsWhenItEnters() {
        Card top = new Opt();
        harness.setLibrary(player1, List.of(top, new Opt()));
        harness.setHand(player1, List.of(new ProctorOfPotential()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(top);
    }

    @Test
    @DisplayName("Surveils 1 when another creature you control enters")
    void surveilsWhenAnotherCreatureEnters() {
        addCreatureReady(player1, new ProctorOfPotential());
        Card top = new Opt();
        harness.setLibrary(player1, List.of(top, new Opt()));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(top);
        assertThat(LibraryHistory.surveilled(gd.turnHistory(), player1.getId())).isTrue();
    }

    @Test
    @DisplayName("Doesn't trigger when an opponent's creature enters")
    void opponentCreatureDoesNotTrigger() {
        addCreatureReady(player1, new ProctorOfPotential());
        harness.setLibrary(player1, List.of(new Opt()));
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(LibraryHistory.surveilled(gd.turnHistory(), player1.getId())).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Can't return from the graveyard if you haven't scried or surveilled this turn")
    void cannotReturnWithoutScryOrSurveil() {
        harness.setGraveyard(player1, List.of(new ProctorOfPotential()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Proctor of Potential");
    }

    @Test
    @DisplayName("Returns from the graveyard with a finality counter after you've scried")
    void returnsAfterScry() {
        harness.setGraveyard(player1, List.of(new ProctorOfPotential()));
        harness.setLibrary(player1, List.of(new Opt(), new Opt(), new Opt()));
        harness.setHand(player1, List.of(new Opt()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of()));

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Proctor of Potential").getCounterCount(CounterType.FINALITY))
                .isEqualTo(1);
        harness.assertNotInGraveyard(player1, "Proctor of Potential");
    }

    @Test
    @DisplayName("Returns from the graveyard with a finality counter after you've surveilled")
    void returnsAfterSurveil() {
        addCreatureReady(player1, new ProctorOfPotential());
        Card inGraveyard = new ProctorOfPotential();
        harness.setGraveyard(player1, List.of(inGraveyard));
        harness.setLibrary(player1, List.of(new Opt(), new Opt()));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(p -> {
                    assertThat(p.getCard().getId()).isEqualTo(inGraveyard.getId());
                    assertThat(p.getCounterCount(CounterType.FINALITY)).isEqualTo(1);
                });
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(inGraveyard);
    }
}
