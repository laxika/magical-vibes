package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AxgardBraggart.class})
class AxgardBraggartTest extends BaseCardTest {

    @Test
    @DisplayName("Boast untaps Axgard Braggart and puts a +1/+1 counter on it")
    void boastUntapsAndAddsCounter() {
        Permanent braggart = addCreatureReady(player1, new AxgardBraggart());
        braggart.tap();
        CombatHistoryFixtures.creatureAttacked(gd, braggart);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(braggart.isTapped()).isFalse();
        assertThat(braggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Boast cannot be activated if Axgard Braggart did not attack this turn")
    void boastRequiresThisCreatureToHaveAttacked() {
        addCreatureReady(player1, new AxgardBraggart());
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("attacked this turn");
    }

    @Test
    @DisplayName("Boast can be activated only once each turn")
    void boastOnlyOncePerTurn() {
        Permanent braggart = addCreatureReady(player1, new AxgardBraggart());
        CombatHistoryFixtures.creatureAttacked(gd, braggart);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once each turn");
    }

    @Test
    @DisplayName("Boast adds a counter even if the creature is already untapped")
    void boastWorksWhileUntapped() {
        Permanent braggart = addCreatureReady(player1, new AxgardBraggart());
        CombatHistoryFixtures.creatureAttacked(gd, braggart);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(braggart.isTapped()).isFalse();
        assertThat(braggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Boast's activation limit applies before the first activation resolves")
    void boastCannotBeActivatedAgainInResponse() {
        Permanent braggart = addCreatureReady(player1, new AxgardBraggart());
        braggart.tap();
        CombatHistoryFixtures.creatureAttacked(gd, braggart);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, null);

        assertThat(braggart.isTapped()).isTrue();
        assertThat(braggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once each turn");

        harness.passBothPriorities();

        assertThat(braggart.isTapped()).isFalse();
        assertThat(braggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Boast can be activated during the end step after a declared attack")
    void boastDuringEndStepAfterDeclaredAttack() {
        Permanent braggart = addCreatureReady(player1, new AxgardBraggart());
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        assertThat(braggart.isTapped()).isTrue();
        harness.forceStep(TurnStep.END_STEP);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(braggart.isTapped()).isFalse();
        assertThat(braggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("On a later turn boast needs a new attack and can then be activated again")
    void attackAndActivationLimitResetEachTurn() {
        Permanent braggart = addCreatureReady(player1, new AxgardBraggart());
        CombatHistoryFixtures.creatureAttacked(gd, braggart);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("attacked this turn");

        CombatHistoryFixtures.creatureAttacked(gd, braggart);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(braggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A player who gains control of Axgard Braggart after it attacked can boast with it")
    void newControllerCanBoastAfterAttack() {
        Permanent braggart = addCreatureReady(player2, new AxgardBraggart());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        braggart.tap();
        CombatHistoryFixtures.creatureAttacked(gd, braggart);
        gd.playerBattlefields.get(player2.getId()).remove(braggart);
        gd.playerBattlefields.get(player1.getId()).add(braggart);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(braggart.isTapped()).isFalse();
        assertThat(braggart.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Each Axgard Braggart has its own boast activation limit")
    void boastLimitIsPerPermanent() {
        Permanent first = addCreatureReady(player1, new AxgardBraggart());
        Permanent second = addCreatureReady(player1, new AxgardBraggart());
        CombatHistoryFixtures.creatureAttacked(gd, first);
        CombatHistoryFixtures.creatureAttacked(gd, second);
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
}
