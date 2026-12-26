package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.b.BirdsOfParadise;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SummonMagusSisters.class, BirdsOfParadise.class, Humility.class})
class SummonMagusSistersTest extends BaseCardTest {

    @Test
    @DisplayName("Entering chooses the random mode and its targets before the chapter resolves")
    void enteringChoosesTheRandomModeAndTargetsBeforeResolution() {
        harness.addToBattlefield(player1, new BirdsOfParadise());
        harness.addToBattlefield(player2, new BirdsOfParadise());

        Permanent saga = harness.enterBattlefieldAndReturn(player1, new SummonMagusSisters());

        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOfAny(
                PendingInteraction.PermanentChoice.class, PendingInteraction.MultiPermanentChoice.class);
    }

    @Test
    @DisplayName("Entering under Humility it has no abilities, so it gets no lore counter, triggers nothing and stays")
    void enteringUnderHumilityGetsNoLoreCounter() {
        harness.addToBattlefield(player2, new Humility());
        harness.addToBattlefield(player2, new BirdsOfParadise());

        Permanent saga = harness.enterBattlefieldAndReturn(player1, new SummonMagusSisters());

        assertThat(saga.getCounterCount(CounterType.LORE)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(saga);
    }

    @Test
    @DisplayName("Counter modes need a target, and the defense mode adds a shield counter")
    void counterModesRequireATargetAndDefenseAddsAShield() {
        Set<String> modes = new HashSet<>();

        for (int i = 0; i < 120 && modes.size() < 2; i++) {
            Permanent saga = harness.addToBattlefieldAndReturn(player1, new SummonMagusSisters());
            Permanent creature = harness.addToBattlefieldAndReturn(player1, new BirdsOfParadise());
            Permanent opponent = harness.addToBattlefieldAndReturn(player2, new BirdsOfParadise());
            int lifeBefore = gd.playerLifeTotals.get(player1.getId());

            advanceToNextChapter();

            boolean counterMode = !fightWasChosen();
            if (counterMode) {
                assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPlayerIds())
                        .isEmpty();
            }
            chooseTarget(counterMode ? creature : opponent);
            harness.passBothPriorities();

            if (creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) == 3) {
                assertThat(creature.getCounterCount(CounterType.SHIELD)).isZero();
                assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
                modes.add("combine");
            } else if (counterMode) {
                assertThat(creature.getCounterCount(CounterType.SHIELD)).isEqualTo(1);
                assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore + 3);
                modes.add("defense");
            }

            gd.playerBattlefields.get(player1.getId()).remove(saga);
            gd.playerBattlefields.get(player1.getId()).remove(creature);
            gd.playerBattlefields.get(player2.getId()).remove(opponent);
        }

        assertThat(modes).containsExactlyInAnyOrder("combine", "defense");
    }

    @Test
    @DisplayName("Each chapter randomly applies a mode with that mode's targets")
    void chaptersRandomlyApplyEachModeWithTheCorrectTargets() {
        Set<String> modes = new HashSet<>();

        for (int i = 0; i < 120 && modes.size() < 3; i++) {
            Permanent saga = harness.addToBattlefieldAndReturn(player1, new SummonMagusSisters());
            Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new BirdsOfParadise());
            Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new BirdsOfParadise());
            int ownCountersBefore = ownCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE);
            int lifeBefore = gd.playerLifeTotals.get(player1.getId());

            advanceToNextChapter();

            chooseTarget(fightWasChosen() ? opposingCreature : ownCreature);
            harness.passBothPriorities();

            if (ownCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) - ownCountersBefore == 3) {
                modes.add("combine");
            }
            if (gd.playerLifeTotals.get(player1.getId()) - lifeBefore == 3) {
                modes.add("defense");
            }
            if (!gd.playerBattlefields.get(player2.getId()).contains(opposingCreature)) {
                modes.add("fight");
            }

            assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(1);

            gd.playerBattlefields.get(player1.getId()).remove(saga);
            gd.playerBattlefields.get(player1.getId()).remove(ownCreature);
            gd.playerBattlefields.get(player2.getId()).remove(opposingCreature);
        }

        assertThat(modes).containsExactlyInAnyOrder("combine", "defense", "fight");
    }

    /** The fight has "up to one" target, the other two modes exactly one: only the fight asks for a choice of several. */
    private boolean fightWasChosen() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class) != null;
    }

    private void chooseTarget(Permanent target) {
        if (fightWasChosen()) {
            harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        } else {
            harness.handlePermanentChosen(player1, target.getId());
        }
    }

    private void advanceToNextChapter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Each chapter resolves, and the Saga is sacrificed after the third")
    void eachChapterResolvesAndTheThirdSacrificesTheSaga() {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new SummonMagusSisters());

        for (int chapter = 1; chapter <= 3; chapter++) {
            advanceToNextChapter();
            assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(chapter);
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(saga);

            if (gd.interaction.isAwaitingInput()) {
                chooseTarget(saga);
            }
            harness.passBothPriorities();

            if (chapter < 3) {
                assertThat(gd.playerBattlefields.get(player1.getId())).contains(saga);
            }
        }

        harness.assertNotOnBattlefield(player1, "Summon: Magus Sisters");
        harness.assertInGraveyard(player1, "Summon: Magus Sisters");
    }

    @Test
    @DisplayName("The fight deals no damage if the Saga leaves before it resolves")
    void fightDoesNoDamageIfTheSagaLeavesBeforeResolution() {
        boolean observedFight = false;

        for (int i = 0; i < 120 && !observedFight; i++) {
            Permanent saga = harness.addToBattlefieldAndReturn(player1, new SummonMagusSisters());
            Permanent opponent = harness.addToBattlefieldAndReturn(player2, new BirdsOfParadise());

            advanceToNextChapter();
            boolean fight = fightWasChosen();
            chooseTarget(fight ? opponent : saga);
            if (fight) {
                gd.playerBattlefields.get(player1.getId()).remove(saga);
            }
            harness.passBothPriorities();

            if (fight) {
                assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponent);
                observedFight = true;
            }
            gd.playerBattlefields.get(player1.getId()).remove(saga);
            gd.playerBattlefields.get(player2.getId()).remove(opponent);
        }

        assertThat(observedFight).isTrue();
    }
}
