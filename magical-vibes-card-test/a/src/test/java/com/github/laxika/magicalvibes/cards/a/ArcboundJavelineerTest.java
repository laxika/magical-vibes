package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BronzeSable;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PunctureBolt;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcboundJavelineer.class, BronzeSable.class, GrizzlyBears.class, Assassinate.class, PunctureBolt.class})
class ArcboundJavelineerTest extends BaseCardTest {

    @Test
    void entersWithOnePlusOneCounter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new ArcboundJavelineer(), "{W}");
        harness.passBothPriorities();

        Permanent javelineer = findPermanent(player1, "Arcbound Javelineer");

        assertThat(javelineer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void removesChosenCountersAndDealsThatMuchDamageToAttackingCreature() {
        Permanent javelineer = addCreatureReady(player1, new ArcboundJavelineer());
        javelineer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);

        harness.activateAbility(player1, 0, 0, null, attacker.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                .isEqualTo(3);
        harness.handleXValueChosen(player1, 2);
        harness.passBothPriorities();

        assertThat(javelineer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(attacker.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    void cannotTargetCreatureThatIsNotAttackingOrBlocking() {
        Permanent javelineer = addCreatureReady(player1, new ArcboundJavelineer());
        javelineer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, 0, null, creature.getId());

        assertThatThrownBy(() -> harness.handleXValueChosen(player1, 1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(javelineer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void modularMayPutItsCounterOnTargetArtifactCreatureWhenItDies() {
        Permanent javelineer = addCreatureReady(player1, new ArcboundJavelineer());
        javelineer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        javelineer.tap();
        Permanent bronzeSable = addCreatureReady(player1, new BronzeSable());

        destroyJavelineer(javelineer);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(bronzeSable.getId());

        harness.handlePermanentChosen(player1, bronzeSable.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(bronzeSable.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void canDamageBlockingCreatureAndPaysCountersBeforeResolution() {
        Permanent javelineer = addCreatureReady(player1, new ArcboundJavelineer());
        javelineer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent blocker = addCreatureReady(player2, new ArcboundJavelineer());
        blocker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        blocker.setBlocking(true);

        harness.activateAbility(player1, 0, 0, null, blocker.getId());
        harness.handleXValueChosen(player1, 1);

        assertThat(javelineer.isTapped()).isTrue();
        assertThat(javelineer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(blocker.getMarkedDamage()).isZero();

        harness.passBothPriorities();

        assertThat(blocker.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    void canChooseZeroWithoutAnyCounters() {
        Permanent javelineer = addCreatureReady(player1, new ArcboundJavelineer());
        Permanent attacker = addCreatureReady(player2, new ArcboundJavelineer());
        attacker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        attacker.setAttacking(true);

        harness.activateAbility(player1, 0, 0, null, attacker.getId());
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(javelineer.isTapped()).isTrue();
        assertThat(javelineer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(attacker.getMarkedDamage()).isZero();
    }

    @Test
    void modularCanTargetOpponentsArtifactCreatureAndUsesAllCountersAtDeath() {
        Permanent javelineer = addCreatureReady(player1, new ArcboundJavelineer());
        javelineer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        javelineer.tap();
        Permanent recipient = addCreatureReady(player2, new ArcboundJavelineer());
        Permanent nonartifact = addCreatureReady(player1, new GrizzlyBears());

        destroyJavelineer(javelineer);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(recipient.getId()).doesNotContain(nonartifact.getId());
        harness.handlePermanentChosen(player1, recipient.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    void modularMayBeDeclined() {
        Permanent javelineer = addCreatureReady(player1, new ArcboundJavelineer());
        javelineer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        javelineer.tap();
        Permanent recipient = addCreatureReady(player1, new ArcboundJavelineer());

        destroyJavelineer(javelineer);
        harness.handlePermanentChosen(player1, recipient.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void abilityDoesNotDamageCreatureThatStopsAttackingBeforeResolution() {
        Permanent javelineer = addCreatureReady(player1, new ArcboundJavelineer());
        javelineer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent attacker = addCreatureReady(player2, new ArcboundJavelineer());
        attacker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        attacker.setAttacking(true);

        harness.activateAbility(player1, 0, 0, null, attacker.getId());
        harness.handleXValueChosen(player1, 1);
        attacker.setAttacking(false);
        harness.passBothPriorities();

        assertThat(attacker.getMarkedDamage()).isZero();
        assertThat(javelineer.isTapped()).isTrue();
        assertThat(javelineer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Cannot remove more +1/+1 counters than Arcbound Javelineer has")
    void cannotRemoveMoreCountersThanItHas() {
        Permanent javelineer = addCreatureReady(player1, new ArcboundJavelineer());
        javelineer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, 2, attacker.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(javelineer.isTapped()).isFalse();
        assertThat(javelineer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Still deals damage when removing its counter makes its own marked damage lethal")
    void dealsDamageAfterDyingToItsOwnCost() {
        Permanent javelineer = addCreatureReady(player1, new ArcboundJavelineer());
        javelineer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        javelineer.setMarkedDamage(1);
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);

        harness.activateAbility(player1, 0, 0, 1, attacker.getId());
        harness.assertInGraveyard(player1, "Arcbound Javelineer");
        assertThat(attacker.getMarkedDamage()).isZero();

        harness.passBothPriorities();

        assertThat(attacker.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Modular counts the +1/+1 counters it had before a -1/-1 counter would cancel them as it dies")
    void modularCountsCountersBeforeMinusCountersCancelThem() {
        Permanent javelineer = addCreatureReady(player1, new ArcboundJavelineer());
        javelineer.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent bronzeSable = addCreatureReady(player1, new BronzeSable());
        harness.setHand(player2, List.of(new PunctureBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player2, 0, javelineer.getId());
        harness.assertInGraveyard(player1, "Arcbound Javelineer");
        harness.handlePermanentChosen(player1, bronzeSable.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(bronzeSable.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private void destroyJavelineer(Permanent javelineer) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Assassinate()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castSorcery(player2, 0, javelineer.getId());
        harness.passBothPriorities();
    }
}
