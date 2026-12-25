package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HistoryOfBenalia;
import com.github.laxika.magicalvibes.cards.t.TheWeatherseedTreaty;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SigurdJarlOfRavensthorpe.class, GrizzlyBears.class, HistoryOfBenalia.class,
        TheWeatherseedTreaty.class})
class SigurdJarlOfRavensthorpeTest extends BaseCardTest {

    @Test
    @DisplayName("Boast puts a lore counter on a Saga and boosts another creature")
    void boastPutsLoreAndBoostsAnotherCreature() {
        Permanent saga = addSaga(0);
        Permanent sigurd = addCreatureReady(player1, new SigurdJarlOfRavensthorpe());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());
        CombatHistoryFixtures.creatureAttacked(gd, sigurd);

        activateBoast(sigurd, saga, 0);

        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(1);
        assertThat(otherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Boast can remove a lore counter without triggering Sigurd's other-creature ability")
    void boastRemovesLoreWithoutBoosting() {
        Permanent saga = addSaga(1);
        Permanent sigurd = addCreatureReady(player1, new SigurdJarlOfRavensthorpe());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());
        CombatHistoryFixtures.creatureAttacked(gd, sigurd);

        activateBoast(sigurd, saga, 1);

        assertThat(saga.getCounterCount(CounterType.LORE)).isZero();
        assertThat(otherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Sigurd's triggered ability cannot target Sigurd himself")
    void triggeredAbilityRequiresAnotherCreature() {
        Permanent saga = addSaga(0);
        Permanent sigurd = addCreatureReady(player1, new SigurdJarlOfRavensthorpe());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());
        CombatHistoryFixtures.creatureAttacked(gd, sigurd);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, 0, null, saga.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Put a lore counter on target Saga you control");

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(sigurd.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid selection");
        harness.handleMultiplePermanentsChosen(player1, List.of(otherCreature.getId()));
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Boast requires an attack and is limited to once each turn")
    void boastRestrictionsApply() {
        Permanent saga = addSaga(0);
        Permanent sigurd = addCreatureReady(player1, new SigurdJarlOfRavensthorpe());

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int sigurdIndex = gd.playerBattlefields.get(player1.getId()).indexOf(sigurd);
        assertThatThrownBy(() -> harness.activateAbility(player1, sigurdIndex, 0, null, saga.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("attacked this turn");

        CombatHistoryFixtures.creatureAttacked(gd, sigurd);
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());
        int firstSigurdIndex = gd.playerBattlefields.get(player1.getId()).indexOf(sigurd);
        harness.activateAbility(player1, firstSigurdIndex, 0, null, saga.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Put a lore counter on target Saga you control");
        harness.handleMultiplePermanentsChosen(player1, List.of(otherCreature.getId()));
        harness.passBothPriorities();

        int finalSigurdIndex = gd.playerBattlefields.get(player1.getId()).indexOf(sigurd);
        assertThatThrownBy(() -> harness.activateAbility(player1, finalSigurdIndex, 0, null, saga.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("once each turn");
    }

    @Test
    @DisplayName("Boast's add-or-remove choice is made on resolution")
    void boastChoosesWhetherToAddOrRemoveOnResolution() {
        Permanent saga = addSaga(1);
        Permanent sigurd = addCreatureReady(player1, new SigurdJarlOfRavensthorpe());
        CombatHistoryFixtures.creatureAttacked(gd, sigurd);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, 0, null, saga.getId());
        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(1);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Remove a lore counter from target Saga you control");
        resolveAllTriggers();

        assertThat(saga.getCounterCount(CounterType.LORE)).isZero();
    }

    @Test
    @DisplayName("Sigurd can put a counter on an opponent's creature")
    void triggeredAbilityCanTargetOpponentsCreature() {
        Permanent saga = addSaga(0);
        Permanent sigurd = addCreatureReady(player1, new SigurdJarlOfRavensthorpe());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        CombatHistoryFixtures.creatureAttacked(gd, sigurd);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, 0, null, saga.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Put a lore counter on target Saga you control");
        harness.handleMultiplePermanentsChosen(player1, List.of(opponentCreature.getId()));
        resolveAllTriggers();

        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(sigurd.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A Saga entering triggers Sigurd without activating boast")
    void sagaEnteringTriggersSigurd() {
        addCreatureReady(player1, new SigurdJarlOfRavensthorpe());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new HistoryOfBenalia()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(otherCreature.getId()));
        resolveAllTriggers();

        assertThat(otherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Read ahead putting two lore counters triggers Sigurd twice")
    void readAheadTriggersForEachLoreCounter() {
        addCreatureReady(player1, new SigurdJarlOfRavensthorpe());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new TheWeatherseedTreaty()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "2");
        Permanent saga = findPermanent(player1, "The Weatherseed Treaty");
        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(2);
        harness.handleMultiplePermanentsChosen(player1, List.of(otherCreature.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(otherCreature.getId()));
        resolveAllTriggers();

        assertThat(otherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Sigurd's controller may choose no creature for the trigger")
    void triggeredAbilityCanChooseNoTarget() {
        Permanent saga = addSaga(0);
        Permanent sigurd = addCreatureReady(player1, new SigurdJarlOfRavensthorpe());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());
        CombatHistoryFixtures.creatureAttacked(gd, sigurd);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, 0, null, saga.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Put a lore counter on target Saga you control");
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(1);
        assertThat(otherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("An opponent's Saga entering does not trigger Sigurd")
    void opponentsSagaEnteringDoesNotTriggerSigurd() {
        addCreatureReady(player1, new SigurdJarlOfRavensthorpe());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());

        harness.enterBattlefieldAndReturn(player2, new HistoryOfBenalia());
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(otherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private Permanent addSaga(int loreCounters) {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new HistoryOfBenalia());
        saga.setCounterCount(CounterType.LORE, loreCounters);
        return saga;
    }

    private void activateBoast(Permanent sigurd, Permanent saga, int modeIndex) {
        Permanent otherCreature = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent != sigurd
                        && permanent.getCard() instanceof GrizzlyBears)
                .findFirst()
                .orElseThrow();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int sigurdIndex = gd.playerBattlefields.get(player1.getId()).indexOf(sigurd);
        harness.activateAbility(player1, sigurdIndex, 0, null, saga.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, modeIndex == 0 ? "Put a lore counter on target Saga you control" : "Remove a lore counter from target Saga you control");
        if (modeIndex == 0) {
            harness.handleMultiplePermanentsChosen(player1, List.of(otherCreature.getId()));
        }
        harness.passBothPriorities();
    }
}
