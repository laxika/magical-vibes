package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.a.Assassinate;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HostOfTheHereafter.class, Assassinate.class, GrizzlyBears.class})
class HostOfTheHereafterTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with two +1/+1 counters")
    void entersWithTwoCounters() {
        Permanent host = castHost();

        assertThat(host.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Another creature's counters move to a creature you control when it dies")
    void anotherCreatureDeathMovesCountersToControlledCreature() {
        Permanent host = castHost();
        Permanent dyingCreature = addCreatureReady(player1, new GrizzlyBears());
        dyingCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        dyingCreature.tap();
        harness.addToBattlefield(player2, new GrizzlyBears());

        destroyWithAssassinateFromPlayerTwo(dyingCreature.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(host.getId()));
        harness.passBothPriorities();

        assertThat(host.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(findPermanent(player2, "Grizzly Bears").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isZero();
    }

    @Test
    @DisplayName("The death trigger only offers creatures you control")
    void deathTriggerTargetsOnlyControlledCreatures() {
        Permanent host = castHost();
        Permanent dyingCreature = addCreatureReady(player1, new GrizzlyBears());
        dyingCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        dyingCreature.tap();
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        destroyWithAssassinateFromPlayerTwo(dyingCreature.getId());

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).doesNotContain(opponentCreature.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(host.getId()));
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("A creature without counters does not trigger the counter transfer")
    void creatureWithoutCountersDoesNotTrigger() {
        castHost();
        Permanent dyingCreature = addCreatureReady(player1, new GrizzlyBears());
        dyingCreature.tap();

        destroyWithAssassinateFromPlayerTwo(dyingCreature.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
    }

    @Test
    @DisplayName("When Host of the Hereafter dies, its counters move to a creature you control")
    void ownDeathMovesCountersToControlledCreature() {
        Permanent host = castHost();
        host.tap();
        Permanent recipient = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        destroyWithAssassinateFromPlayerTwo(host.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(recipient.getId()));
        harness.passBothPriorities();

        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("The controller may choose zero targets when another creature dies")
    void mayDeclineTargetForAnotherCreatureDeath() {
        Permanent host = castHost();
        Permanent dyingCreature = addCreatureReady(player1, new GrizzlyBears());
        dyingCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        dyingCreature.tap();

        destroyWithAssassinateFromPlayerTwo(dyingCreature.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(host.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("The controller may choose zero targets when Host itself dies")
    void mayDeclineTargetForOwnDeath() {
        Permanent host = castHost();
        host.tap();
        Permanent recipient = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        destroyWithAssassinateFromPlayerTwo(host.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("All counter types on a dying ally are placed on the recipient")
    void transfersMixedCounterTypes() {
        Permanent host = castHost();
        Permanent dyingCreature = addCreatureReady(player1, new GrizzlyBears());
        dyingCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        dyingCreature.setCounterCount(CounterType.CHARGE, 3);
        dyingCreature.tap();

        destroyWithAssassinateFromPlayerTwo(dyingCreature.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(host.getId()));
        harness.passBothPriorities();

        assertThat(host.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(host.getCounterCount(CounterType.CHARGE)).isEqualTo(3);
    }

    @Test
    @DisplayName("A dying ally with only nonstat counters still triggers")
    void transfersCountersWithoutPlusOneCounters() {
        Permanent host = castHost();
        Permanent dyingCreature = addCreatureReady(player1, new GrizzlyBears());
        dyingCreature.setCounterCount(CounterType.CHARGE, 3);
        dyingCreature.tap();

        destroyWithAssassinateFromPlayerTwo(dyingCreature.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(host.getId()));
        harness.passBothPriorities();

        assertThat(host.getCounterCount(CounterType.CHARGE)).isEqualTo(3);
        assertThat(host.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("An opponent's creature dying with counters does not trigger")
    void opponentCreatureDeathDoesNotTrigger() {
        Permanent host = castHost();
        Permanent dyingCreature = addCreatureReady(player2, new GrizzlyBears());
        dyingCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        dyingCreature.tap();

        destroyWithAssassinateFromPlayerTwo(dyingCreature.getId());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(host.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Host dying without counters does not trigger")
    void ownDeathWithoutCountersDoesNotTrigger() {
        Permanent host = castHost();
        host.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        host.tap();
        Permanent recipient = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        destroyWithAssassinateFromPlayerTwo(host.getId());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void destroyWithAssassinateFromPlayerTwo(UUID targetId) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Assassinate()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player2, 0, targetId);
    }

    private Permanent castHost() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new HostOfTheHereafter(), "{2}{B}{G}");
        harness.passBothPriorities();
        return findPermanent(player1, "Host of the Hereafter");
    }
}
