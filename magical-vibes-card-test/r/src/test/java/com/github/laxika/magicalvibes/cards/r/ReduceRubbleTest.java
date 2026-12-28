package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ReduceRubble.class, Forest.class, LlanowarElves.class, GrizzlyBears.class})
class ReduceRubbleTest extends BaseCardTest {

    @Test
    @DisplayName("Reduce counters spell when opponent cannot pay {3}")
    void reduceCountersWhenOpponentCannotPay() {
        LlanowarElves elves = new LlanowarElves();
        harness.setHand(player1, List.of(elves));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.setHand(player2, List.of(new ReduceRubble()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, elves.getId());

        harness.assertInGraveyard(player1, "Llanowar Elves");
        harness.assertNotOnBattlefield(player1, "Llanowar Elves");
        harness.assertInGraveyard(player2, "Reduce // Rubble");
    }

    @Test
    @DisplayName("Reduce does not counter when opponent pays {3}")
    void reduceDoesNotCounterWhenOpponentPays() {
        LlanowarElves elves = new LlanowarElves();
        harness.setHand(player1, List.of(elves));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.setHand(player2, List.of(new ReduceRubble()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, elves.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Llanowar Elves");
        harness.assertInGraveyard(player2, "Reduce // Rubble");
    }

    @Test
    @DisplayName("Rubble from graveyard locks up to three lands then exiles")
    void rubbleLocksLandsThenExiles() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setGraveyard(player1, List.of(new ReduceRubble()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castFlashback(player1, 0, List.of(first.getId(), second.getId(), third.getId()));
        harness.passBothPriorities();

        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, first.getId())).isEqualTo(1);
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, second.getId())).isEqualTo(1);
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, third.getId())).isEqualTo(1);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(c -> c.getName().equals("Reduce // Rubble"));
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Reduce // Rubble"));
    }

    @Test
    @DisplayName("Rubble may target fewer than three lands")
    void rubbleMayTargetFewerLands() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setGraveyard(player1, List.of(new ReduceRubble()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveFlashback(player1, 0, land.getId());

        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, land.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Rubble cannot target a nonland permanent")
    void rubbleRejectsNonland() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new ReduceRubble()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, List.of(bears.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Rubble requires sorcery timing")
    void rubbleRequiresSorceryTiming() {
        harness.setGraveyard(player1, List.of(new ReduceRubble()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery-speed");
    }

    @Test
    @DisplayName("Reduce allows declining payment even with enough mana")
    void reduceCountersWhenPaymentDeclined() {
        LlanowarElves elves = new LlanowarElves();
        harness.setHand(player1, List.of(elves));
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.setHand(player2, List.of(new ReduceRubble()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, elves.getId());
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Llanowar Elves");
        harness.assertNotOnBattlefield(player1, "Llanowar Elves");
    }

    @Test
    @DisplayName("Reduce offers payment when mana can be produced from untapped lands")
    void reduceAllowsManaAbilitiesDuringPayment() {
        LlanowarElves elves = new LlanowarElves();
        harness.setHand(player1, List.of(elves));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player2, List.of(new ReduceRubble()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, elves.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.assertNotInGraveyard(player1, "Llanowar Elves");
    }

    @Test
    @DisplayName("Rubble can resolve with zero targets and is still exiled")
    void rubbleAllowsZeroTargets() {
        harness.setGraveyard(player1, List.of(new ReduceRubble()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castFlashback(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Reduce // Rubble"));
    }

    @Test
    @DisplayName("Rubble does not tap lands and prevents only their controller's next untap")
    void rubblePreventsExactlyNextUntapWithoutTapping() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setGraveyard(player1, List.of(new ReduceRubble()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveFlashback(player1, 0, land.getId());
        assertThat(land.isTapped()).isFalse();
        land.tap();

        harness.performUntapStep(player1);
        harness.performUntapStep(player2);
        assertThat(land.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(land.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Rubble rejects more than three land targets")
    void rubbleRejectsFourTargets() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent fourth = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setGraveyard(player1, List.of(new ReduceRubble()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0,
                List.of(first.getId(), second.getId(), third.getId(), fourth.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Rubble is exiled when countered and does not affect its targets")
    void rubbleIsExiledWhenCountered() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        land.tap();
        ReduceRubble rubble = new ReduceRubble();
        harness.setGraveyard(player1, List.of(rubble));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.setHand(player2, List.of(new ReduceRubble()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castFlashback(player1, 0, land.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, rubble.getId());

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getId().equals(rubble.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        harness.performUntapStep(player2);
        assertThat(land.isTapped()).isFalse();
    }
}
