package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcusAcolyte.class, GrizzlyBears.class})
class ArcusAcolyteTest extends BaseCardTest {

    @Test
    @DisplayName("Arcus Acolyte can outlast itself")
    void outlastsItself() {
        Permanent acolyte = addCreatureReady(player1, new ArcusAcolyte());
        prepareForSorceryAction();
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(acolyte.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(acolyte.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Arcus Acolyte grants outlast to other counterless creatures you control")
    void grantsOutlastToOtherCounterlessCreatures() {
        Permanent acolyte = addCreatureReady(player1, new ArcusAcolyte());
        Permanent counterlessCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent creatureWithCounter = addCreatureReady(player1, new GrizzlyBears());
        creatureWithCounter.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent opposingCreature = addCreatureReady(player2, new GrizzlyBears());

        assertThat(gs.getEffectiveActivatedAbilities(gd, acolyte)).hasSize(1);
        assertThat(gs.getEffectiveActivatedAbilities(gd, counterlessCreature)).hasSize(1);
        assertThat(gs.getEffectiveActivatedAbilities(gd, creatureWithCounter)).isEmpty();
        assertThat(gs.getEffectiveActivatedAbilities(gd, opposingCreature)).isEmpty();

        prepareForSorceryAction();
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(counterlessCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Arcus Acolyte can still outlast itself while it has a +1/+1 counter")
    void ownOutlastRemainsAvailableWithCounters() {
        Permanent acolyte = addCreatureReady(player1, new ArcusAcolyte());
        acolyte.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        prepareForSorceryAction();
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(acolyte.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(acolyte.isTapped()).isTrue();
    }

    @Test
    @DisplayName("An activated granted outlast still resolves after Arcus Acolyte leaves the battlefield")
    void grantedOutlastResolvesAfterGrantingCreatureLeaves() {
        Permanent acolyte = addCreatureReady(player1, new ArcusAcolyte());
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        prepareForSorceryAction();
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 1, 0, null, null);
        gd.playerBattlefields.get(player1.getId()).remove(acolyte);
        gd.playerGraveyards.get(player1.getId()).add(acolyte.getCard());
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(creature.isTapped()).isTrue();
        assertThat(gs.getEffectiveActivatedAbilities(gd, creature)).isEmpty();
    }

    @Test
    @DisplayName("A creature loses the granted outlast when it gets a +1/+1 counter and regains it when the counter is gone")
    void grantedOutlastIsLostWithCounterAndReturnsWithoutIt() {
        addCreatureReady(player1, new ArcusAcolyte());
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        prepareForSorceryAction();
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        creature.untap();
        assertThat(gs.getEffectiveActivatedAbilities(gd, creature)).isEmpty();
        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        prepareForSorceryAction();
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Outlast cannot be activated during your upkeep")
    void outlastCannotBeActivatedOutsideMainPhase() {
        Permanent acolyte = addCreatureReady(player1, new ArcusAcolyte());
        prepareForSorceryAction();
        harness.forceStep(TurnStep.UPKEEP);
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(acolyte.isTapped()).isFalse();
        assertThat(acolyte.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Outlast cannot be activated with priority during an opponent's main phase")
    void outlastCannotBeActivatedDuringOpponentsMainPhase() {
        Permanent acolyte = addCreatureReady(player1, new ArcusAcolyte());
        prepareForSorceryAction();
        harness.forceActivePlayer(player2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.passPriority(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(acolyte.isTapped()).isFalse();
        assertThat(acolyte.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Granted outlast cannot be activated while another ability is on the stack")
    void grantedOutlastCannotBeActivatedWithNonemptyStack() {
        addCreatureReady(player1, new ArcusAcolyte());
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        prepareForSorceryAction();
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.activateAbility(player1, 0, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(creature.isTapped()).isFalse();
        harness.passBothPriorities();
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Outlast cannot be paid with mana that is neither green nor white")
    void outlastRequiresGreenOrWhiteMana() {
        Permanent acolyte = addCreatureReady(player1, new ArcusAcolyte());
        prepareForSorceryAction();
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(acolyte.isTapped()).isFalse();
        assertThat(acolyte.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A creature with only a -1/-1 counter has the granted outlast")
    void creatureWithOnlyMinusCounterHasOutlast() {
        addCreatureReady(player1, new ArcusAcolyte());
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        creature.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        prepareForSorceryAction();
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isTrue();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Two Arcus Acolytes grant outlast to each other, and one with a +1/+1 counter keeps only its own")
    void twoAcolytesGrantOutlastToEachOther() {
        Permanent first = addCreatureReady(player1, new ArcusAcolyte());
        Permanent second = addCreatureReady(player1, new ArcusAcolyte());
        assertThat(gs.getEffectiveActivatedAbilities(gd, first)).hasSize(2);
        assertThat(gs.getEffectiveActivatedAbilities(gd, second)).hasSize(2);
        prepareForSorceryAction();
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 1, 1, null, null);
        harness.passBothPriorities();

        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.isTapped()).isTrue();
        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(first.isTapped()).isFalse();
        assertThat(gs.getEffectiveActivatedAbilities(gd, first)).hasSize(2);
        assertThat(gs.getEffectiveActivatedAbilities(gd, second)).hasSize(1);
    }

    @Test
    @DisplayName("Granted outlast cannot be activated by a summoning sick creature")
    void grantedOutlastCannotBeActivatedWhileSummoningSick() {
        addCreatureReady(player1, new ArcusAcolyte());
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        creature.setSummoningSick(true);
        prepareForSorceryAction();
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(creature.isTapped()).isFalse();
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void prepareForSorceryAction() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
