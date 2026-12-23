package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DogmeatEverLoyal;
import com.github.laxika.magicalvibes.cards.s.SecuritronSquadron;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AssaultronDominator.class, SecuritronSquadron.class, DogmeatEverLoyal.class})
class AssaultronDominatorTest extends BaseCardTest {

    @Test
    @DisplayName("Its controller gets two energy counters when it enters")
    void entersWithTwoEnergyCounters() {
        Permanent dominator = harness.enterBattlefieldAndReturn(player1, new AssaultronDominator());
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(dominator.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @ParameterizedTest
    @DisplayName("Paying one energy puts the chosen counter on the attacking artifact creature")
    @CsvSource({
            "Put a +1/+1 counter on that creature, PLUS_ONE_PLUS_ONE",
            "Put a first strike counter on that creature, FIRST_STRIKE",
            "Put a trample counter on that creature, TRAMPLE"
    })
    void paysEnergyAndPutsTheChosenCounterOnTheAttackingArtifactCreature(
            String choice, CounterType counterType) {
        addCreatureReady(player1, new AssaultronDominator());
        Permanent attacker = addCreatureReady(player1, new SecuritronSquadron());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        declareAttackers(List.of(1));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, choice);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(attacker.getCounterCount(counterType)).isEqualTo(1);
        if (counterType == CounterType.FIRST_STRIKE) {
            assertThat(gqs.hasKeyword(gd, attacker, Keyword.FIRST_STRIKE)).isTrue();
        } else if (counterType == CounterType.TRAMPLE) {
            assertThat(gqs.hasKeyword(gd, attacker, Keyword.TRAMPLE)).isTrue();
        }
    }

    @Test
    @DisplayName("Doesn't trigger when a nonartifact creature attacks")
    void doesNotTriggerForNonartifactCreature() {
        addCreatureReady(player1, new AssaultronDominator());
        Permanent attacker = addCreatureReady(player1, new DogmeatEverLoyal());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        declareAttackers(List.of(1));
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(attacker.getCounterCount(CounterType.FIRST_STRIKE)).isZero();
        assertThat(attacker.getCounterCount(CounterType.TRAMPLE)).isZero();
    }

    @Test
    @DisplayName("Declining to pay keeps the energy and puts no counter")
    void canDeclineToPayEnergy() {
        addCreatureReady(player1, new AssaultronDominator());
        Permanent attacker = addCreatureReady(player1, new SecuritronSquadron());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        declareAttackers(List.of(1));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(attacker.getCounterCount(CounterType.FIRST_STRIKE)).isZero();
        assertThat(attacker.getCounterCount(CounterType.TRAMPLE)).isZero();
    }

    @Test
    @DisplayName("Puts no counter when its controller has no energy")
    void cannotPutACounterWithoutEnergy() {
        addCreatureReady(player1, new AssaultronDominator());
        Permanent attacker = addCreatureReady(player1, new SecuritronSquadron());
        gd.playerEnergyCounters.put(player1.getId(), 0);

        declareAttackers(List.of(1));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(attacker.getCounterCount(CounterType.FIRST_STRIKE)).isZero();
        assertThat(attacker.getCounterCount(CounterType.TRAMPLE)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Triggers when it attacks itself")
    void triggersForItsOwnAttack() {
        Permanent dominator = addCreatureReady(player1, new AssaultronDominator());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Put a +1/+1 counter on that creature");

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(dominator.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Triggers separately for each attacking artifact creature, each with its own payment")
    void triggersForEachAttackingArtifactCreature() {
        Permanent dominator = addCreatureReady(player1, new AssaultronDominator());
        Permanent squadron = addCreatureReady(player1, new SecuritronSquadron());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0, 1));
        assertThat(gd.stack).hasSize(2);

        for (int i = 0; i < 2; i++) {
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
            harness.handleListChoice(player1, "Put a +1/+1 counter on that creature");
        }

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(dominator.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(squadron.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Energy can still be paid after the attacker left, but no other creature gets the counter")
    void putsNoCounterElsewhereWhenTheAttackerLeft() {
        Permanent dominator = addCreatureReady(player1, new AssaultronDominator());
        Permanent attacker = addCreatureReady(player1, new SecuritronSquadron());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        declareAttackers(List.of(1));
        gd.playerBattlefields.get(player1.getId()).remove(attacker);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Put a +1/+1 counter on that creature");

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(dominator.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The attack trigger still resolves after Assaultron Dominator left the battlefield")
    void attackTriggerStillResolvesAfterDominatorLeaves() {
        Permanent dominator = addCreatureReady(player1, new AssaultronDominator());
        Permanent attacker = addCreatureReady(player1, new SecuritronSquadron());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        declareAttackers(List.of(1));
        gd.playerBattlefields.get(player1.getId()).remove(dominator);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Put a trample counter on that creature");

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(attacker.getCounterCount(CounterType.TRAMPLE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Doesn't trigger when an opponent's artifact creature attacks")
    void doesNotTriggerForOpponentsArtifactCreature() {
        addCreatureReady(player1, new AssaultronDominator());
        Permanent attacker = addCreatureReady(player2, new SecuritronSquadron());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(attacker.getCounterCount(CounterType.FIRST_STRIKE)).isZero();
        assertThat(attacker.getCounterCount(CounterType.TRAMPLE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(com.github.laxika.magicalvibes.model.PendingInteraction.BlockerDeclaration.class);
    }

}
