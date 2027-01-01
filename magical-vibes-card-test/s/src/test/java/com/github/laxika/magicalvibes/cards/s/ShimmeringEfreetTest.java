package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.p.PhyrexianWalker;
import com.github.laxika.magicalvibes.cards.t.TimeAndTide;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ShimmeringEfreet.class, PhyrexianWalker.class, TimeAndTide.class})
class ShimmeringEfreetTest extends BaseCardTest {

    @Test
    @DisplayName("Phasing in presents a mandatory creature target to phase out")
    void phasesInPresentsTargetChoice() {
        Permanent efreet = addCreatureReady(player1, new ShimmeringEfreet());
        Permanent walker = addCreatureReady(player2, new PhyrexianWalker());

        emptyBothHands();
        advanceToNextTurnUpkeep(); // player2
        advanceToNextTurnUpkeep(); // player1 untap — efreet phases out

        assertThat(gd.phasedOutPermanents.get(player1.getId())).contains(efreet);

        advanceToNextTurnUpkeep(); // player2
        advanceToNextTurnUpkeep(); // player1 untap — efreet phases in → upkeep target choice

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(efreet);
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PermanentChoice.class);

        harness.handlePermanentChosen(player1, walker.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(walker);
        assertThat(gd.phasedOutPermanents.get(player2.getId())).contains(walker);
        // The chosen target phases out, never the Efreet that granted the ability.
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(efreet);
        assertThat(gd.phasedOutPermanents.get(player1.getId())).doesNotContain(efreet);
    }

    @Test
    @DisplayName("Can phase out itself when it phases in")
    void canTargetSelf() {
        Permanent efreet = addCreatureReady(player1, new ShimmeringEfreet());

        emptyBothHands();
        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep(); // phases out
        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep(); // phases in

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PermanentChoice.class);

        harness.handlePermanentChosen(player1, efreet.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(efreet);
        assertThat(gd.phasedOutPermanents.get(player1.getId())).contains(efreet);
    }

    @Test
    @DisplayName("Target phases in and untaps during its controller's next untap step")
    void targetReturnsOnItsControllersNextUntap() {
        Permanent efreet = addCreatureReady(player1, new ShimmeringEfreet());
        Permanent walker = addCreatureReady(player2, new PhyrexianWalker());

        emptyBothHands();
        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep();
        advanceToNextTurnUpkeep();
        walker.tap();

        harness.handlePermanentChosen(player1, walker.getId());
        harness.passBothPriorities();

        assertThat(gd.phasedOutPermanents.get(player2.getId())).contains(walker);
        assertThat(walker.isTapped()).isTrue();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();

        advanceToNextTurnUpkeep();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(walker);
        assertThat(gd.phasedOutPermanents.get(player2.getId())).doesNotContain(walker);
        assertThat(walker.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(efreet);
    }

    @Test
    @DisplayName("Time and Tide causes a phase-in trigger outside the untap step")
    @CardUsed({ShimmeringEfreet.class, PhyrexianWalker.class, TimeAndTide.class})
    void spellDrivenPhaseInTriggersImmediately() {
        Permanent efreet = addCreatureReady(player1, new ShimmeringEfreet());
        Permanent walker = addCreatureReady(player2, new PhyrexianWalker());
        advanceToUpkeep(player1);
        assertThat(gd.phasedOutPermanents.get(player1.getId())).contains(efreet);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new TimeAndTide(), "{U}{U}");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(efreet);
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gd.currentStep).isEqualTo(TurnStep.PRECOMBAT_MAIN);

        harness.handlePermanentChosen(player1, walker.getId());
        harness.passBothPriorities();

        assertThat(gd.phasedOutPermanents.get(player2.getId())).contains(walker);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(efreet);
    }
}
