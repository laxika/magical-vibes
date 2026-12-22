package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.h.HeraldOfAnafenza;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbzanFalconer.class, AgathasSoulCauldron.class, AinokBondKin.class, HeraldOfAnafenza.class})
class AbzanFalconerTest extends BaseCardTest {

    @Test
    @DisplayName("Outlast puts a +1/+1 counter on Abzan Falconer and taps it")
    void outlastPutsCounterAndTaps() {
        Permanent falconer = addFalconerReady(player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(falconer.isTapped()).isTrue();
        harness.passBothPriorities();

        assertThat(falconer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Outlast cannot be activated outside sorcery speed")
    void outlastRequiresSorcerySpeed() {
        addFalconerReady(player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
    }

    @Test
    @DisplayName("A creature you control with a +1/+1 counter has flying")
    void counteredOwnCreatureHasFlying() {
        Permanent falconer = addFalconerReady(player1);
        Permanent creature = addCreatureReady(player1, new AinokBondKin());
        falconer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThat(gqs.hasKeyword(gd, falconer, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Creatures without a +1/+1 counter and opponents' creatures do not gain flying")
    void onlyCounteredOwnCreaturesHaveFlying() {
        addFalconerReady(player1);
        Permanent uncountered = addCreatureReady(player1, new AinokBondKin());
        Permanent opponentCreature = addCreatureReady(player2, new AinokBondKin());
        opponentCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThat(gqs.hasKeyword(gd, uncountered, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Flying is lost when the +1/+1 counter is removed")
    void flyingEndsWhenCounterIsRemoved() {
        addFalconerReady(player1);
        Permanent creature = addCreatureReady(player1, new AinokBondKin());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();

        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Outlast cannot pay its tap cost while summoning sick")
    void outlastRequiresNoSummoningSickness() {
        Permanent falconer = harness.addToBattlefieldAndReturn(player1, new AbzanFalconer());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");
        assertThat(falconer.isTapped()).isFalse();
        assertThat(falconer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Outlast cannot be activated when Falconer is already tapped")
    void outlastRequiresUntappedSource() {
        Permanent falconer = addFalconerReady(player1);
        falconer.tap();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tapped");
        assertThat(falconer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Outlast requires white mana")
    void outlastRequiresWhiteMana() {
        Permanent falconer = addFalconerReady(player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(falconer.isTapped()).isFalse();
        assertThat(falconer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Outlast cannot be activated in response to another outlast ability")
    void outlastRequiresEmptyStack() {
        addFalconerReady(player1);
        Permanent secondFalconer = addFalconerReady(player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.activateAbility(player1, 0, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("stack is empty");
        assertThat(secondFalconer.isTapped()).isFalse();
        harness.passBothPriorities();
        assertThat(secondFalconer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Flying is lost when Abzan Falconer leaves the battlefield")
    void flyingEndsWhenFalconerLeaves() {
        Permanent falconer = addFalconerReady(player1);
        Permanent creature = addCreatureReady(player1, new AinokBondKin());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(falconer);
        gd.playerGraveyards.get(player1.getId()).add(falconer.getCard());

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("A different counter type does not grant flying")
    void otherCountersDoNotGrantFlying() {
        addFalconerReady(player1);
        Permanent creature = addCreatureReady(player1, new AinokBondKin());
        creature.setCounterCount(CounterType.CHARGE, 1);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Outlast cannot be activated during an opponent's main phase")
    void outlastRequiresOwnTurn() {
        Permanent falconer = addFalconerReady(player1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
        assertThat(falconer.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A countered creature can't be blocked by a creature without flying or reach")
    void grantedFlyingPreventsGroundBlock() {
        addFalconerReady(player1);
        Permanent attacker = addCreatureReady(player1, new AinokBondKin());
        attacker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        addCreatureReady(player2, new AinokBondKin());

        declareAttackersAndPrepareBlockers(List.of(1));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("flying");
    }

    @Test
    @CardUsed({AbzanFalconer.class, AgathasSoulCauldron.class, HeraldOfAnafenza.class})
    @DisplayName("Falconer's outlast ability gained by Herald of Anafenza triggers Herald when activated")
    void gainedOutlastTriggersHerald() {
        Permanent cauldron = harness.addToBattlefieldAndReturn(player1, new AgathasSoulCauldron());
        Permanent herald = addCreatureReady(player1, new HeraldOfAnafenza());
        herald.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.addToExile(player1.getId(), new AbzanFalconer(), cauldron.getId());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 1, 1, null, null);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(herald.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(countPermanents(player1, "Warrior")).isEqualTo(1);
    }

    private Permanent addFalconerReady(Player player) {
        return addCreatureReady(player, new AbzanFalconer());
    }
}
