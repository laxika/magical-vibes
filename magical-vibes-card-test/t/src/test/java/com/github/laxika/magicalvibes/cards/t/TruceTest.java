package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.o.OmenMachine;
import com.github.laxika.magicalvibes.cards.s.SpiritOfTheLabyrinth;
import com.github.laxika.magicalvibes.cards.z.ZursWeirding;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Truce.class, ZursWeirding.class})
class TruceTest extends BaseCardTest {

    private void castTruce() {
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Truce(), new Truce(), new Truce()));
        harness.setLibrary(player2, List.of(new Truce(), new Truce(), new Truce()));
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.castFromHand(player1, new Truce(), "{2}{W}");
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Each player draws two: no one gains life")
    void bothDrawTwo() {
        castTruce();

        // Active player (player1) chooses first.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();
        harness.handleXValueChosen(player1, 2);
        // Then the non-active player chooses.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();
        harness.handleXValueChosen(player2, 2);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Drawing fewer than two grants 2 life per card skipped, per player")
    void partialDrawsGainLife() {
        castTruce();

        // player1 draws 0 -> gains 4 life; player2 draws 1 -> gains 2 life.
        harness.handleXValueChosen(player1, 0);
        harness.handleXValueChosen(player2, 1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        harness.assertLife(player1, 24);
        harness.assertLife(player2, 22);
    }

    @Test
    @DisplayName("Active player chooses first even when the nonactive player casts Truce")
    void activePlayerChoosesFirstWhenNonactivePlayerCasts() {
        harness.forceActivePlayer(player2);
        castTruce();

        PendingInteraction.XValueChoice choice = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());

        harness.handleXValueChosen(player2, 0);
        harness.handleXValueChosen(player1, 2);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 24);
    }

    @Test
    @DisplayName("Cannot choose to draw more than two")
    void cannotDrawMoreThanTwo() {
        castTruce();

        assertThatThrownBy(() -> harness.handleXValueChosen(player1, 3))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Both players choose before drawing, then a draw replacement resolves before any life is gained")
    void resolvesDrawReplacementAfterEveryChoiceAndBeforeLifeGain() {
        harness.addToBattlefield(player1, new ZursWeirding());
        castTruce();

        harness.handleXValueChosen(player1, 1);

        // CR 608.2e: the next player chooses before anyone draws, so no replacement prompt exists yet.
        PendingInteraction.XValueChoice nextChoice =
                gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(nextChoice).isNotNull();
        assertThat(nextChoice.playerId()).isEqualTo(player2.getId());
        harness.assertLife(player1, 20);

        harness.handleXValueChosen(player2, 0);

        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);

        harness.handleMayAbilityChosen(player2, true);

        harness.assertLife(player1, 24);
        harness.assertLife(player2, 22);
    }

    @Test
    @DisplayName("Life gain waits until every player has finished drawing")
    void lifeGainWaitsUntilAllDrawsFinish() {
        harness.addToBattlefield(player1, new ZursWeirding());
        castTruce();

        harness.handleXValueChosen(player1, 0);
        harness.assertLife(player1, 20);

        harness.handleXValueChosen(player2, 1);
        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        harness.assertLife(player1, 20);

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        harness.assertLife(player1, 24);
        harness.assertLife(player2, 22);
    }

    @Test
    @CardUsed({SpiritOfTheLabyrinth.class})
    @DisplayName("A player who can't draw more than one card each turn can choose no more than one (CR 121.2b)")
    void noMoreThanCanBeDrawnIsOffered() {
        harness.addToBattlefield(player2, new SpiritOfTheLabyrinth());
        castTruce();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue()).isEqualTo(1);
        harness.handleXValueChosen(player1, 1);
        harness.handleXValueChosen(player2, 0);

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 24);
    }

    @Test
    @CardUsed({OmenMachine.class})
    @DisplayName("Players who can't draw are asked nothing and gain life for both cards (CR 121.3)")
    void playersWhoCannotDrawAreNotAsked() {
        harness.addToBattlefield(player2, new OmenMachine());
        castTruce();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player1, 24);
        harness.assertLife(player2, 24);
    }
}
