package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DrossGolem;
import com.github.laxika.magicalvibes.cards.d.DroolingOgre;
import com.github.laxika.magicalvibes.cards.e.EchoingDecay;
import com.github.laxika.magicalvibes.cards.o.Oxidize;
import com.github.laxika.magicalvibes.cards.p.PunctureBlast;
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

@CardUsed({ArcboundHybrid.class, DrossGolem.class, DroolingOgre.class, EchoingDecay.class,
        Oxidize.class, PunctureBlast.class})
class ArcboundHybridTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with two +1/+1 counters")
    void entersWithTwoPlusOnePlusOneCounters() {
        harness.castFromHand(player1, new ArcboundHybrid(), "{4}");
        harness.passBothPriorities();

        Permanent hybrid = findPermanent(player1, "Arcbound Hybrid");
        assertThat(hybrid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Modular targets only artifact creatures and may put its counters on the target when it dies")
    void modularMayPutItsCountersOnTargetArtifactCreatureWhenItDies() {
        Permanent hybrid = addCreatureReady(player1, new ArcboundHybrid());
        hybrid.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent drossGolem = addCreatureReady(player1, new DrossGolem());
        Permanent opponentDrossGolem = addCreatureReady(player2, new DrossGolem());
        Permanent ogre = addCreatureReady(player1, new DroolingOgre());

        destroyHybrid(hybrid);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds())
                .contains(drossGolem.getId(), opponentDrossGolem.getId())
                .doesNotContain(ogre.getId());

        harness.handlePermanentChosen(player1, drossGolem.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(drossGolem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Declining modular puts no counters on the target")
    void modularMayDeclineToPutItsCountersOnTargetArtifactCreature() {
        Permanent hybrid = addCreatureReady(player1, new ArcboundHybrid());
        hybrid.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent drossGolem = addCreatureReady(player1, new DrossGolem());

        destroyHybrid(hybrid);

        harness.handlePermanentChosen(player1, drossGolem.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(drossGolem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Can attack for two on the turn it enters")
    void canAttackOnTheTurnItEnters() {
        harness.castFromHand(player1, new ArcboundHybrid(), "{4}");
        harness.passBothPriorities();

        declareAttackers(List.of(0));
        resolveCombat(player1);

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Modular moves the number of counters it died with and adds to the target's own counters")
    void modularUsesTheActualCounterCountAndAddsToExistingCounters() {
        Permanent hybrid = addCreatureReady(player1, new ArcboundHybrid());
        hybrid.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent golem = addCreatureReady(player1, new DrossGolem());
        golem.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        destroyHybrid(hybrid);
        harness.handlePermanentChosen(player1, golem.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Modular can put its counters on an opponent's artifact creature")
    void modularCanGiveCountersToAnOpponentsArtifactCreature() {
        Permanent hybrid = addCreatureReady(player1, new ArcboundHybrid());
        hybrid.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent golem = addCreatureReady(player2, new DrossGolem());

        destroyHybrid(hybrid);
        harness.handlePermanentChosen(player1, golem.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Modular is removed from the stack when there is no artifact creature to target")
    void modularDoesNothingWhenNoArtifactCreatureRemains() {
        Permanent hybrid = addCreatureReady(player1, new ArcboundHybrid());
        hybrid.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent ogre = addCreatureReady(player1, new DroolingOgre());

        destroyHybrid(hybrid);

        harness.assertInGraveyard(player1, "Arcbound Hybrid");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(ogre.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The modular prompt describes +1/+1 counters")
    void modularChoiceDescribesPlusOnePlusOneCounters() {
        Permanent hybrid = addCreatureReady(player1, new ArcboundHybrid());
        hybrid.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent golem = addCreatureReady(player1, new DrossGolem());

        destroyHybrid(hybrid);
        harness.handlePermanentChosen(player1, golem.getId());
        harness.passBothPriorities();

        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice.description().renderPublic()).contains("+1/+1").doesNotContain("-1/-1");
        harness.handleMayAbilityChosen(player1, false);
    }

    @Test
    @DisplayName("Dying to -1/-1 counters still gives the target every +1/+1 counter it had")
    void modularCountsPlusOneCountersWhenKilledByMinusOneCounters() {
        Permanent hybrid = addCreatureReady(player1, new ArcboundHybrid());
        hybrid.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent golem = addCreatureReady(player1, new DrossGolem());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new PunctureBlast()));
        harness.addMana(player2, ManaColor.RED, 3);
        harness.castAndResolveInstant(player2, 0, hybrid.getId());

        harness.assertInGraveyard(player1, "Arcbound Hybrid");
        harness.handlePermanentChosen(player1, golem.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(golem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(golem.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Two that die at the same time can't target each other with modular")
    void simultaneouslyDyingHybridsCannotTargetEachOther() {
        Permanent first = addCreatureReady(player1, new ArcboundHybrid());
        first.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent second = addCreatureReady(player1, new ArcboundHybrid());
        second.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        destroyHybrid(first);

        harness.assertNotOnBattlefield(player1, "Arcbound Hybrid");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Modular doesn't resolve when its target has left the battlefield")
    void modularDoesNotResolveWhenItsTargetIsDestroyedInResponse() {
        Permanent hybrid = addCreatureReady(player1, new ArcboundHybrid());
        hybrid.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent golem = addCreatureReady(player1, new DrossGolem());
        Permanent otherGolem = addCreatureReady(player2, new DrossGolem());

        destroyHybrid(hybrid);
        harness.handlePermanentChosen(player1, golem.getId());

        harness.setHand(player2, List.of(new Oxidize()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player2, 0, golem.getId());
        harness.assertInGraveyard(player1, "Dross Golem");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(otherGolem.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void destroyHybrid(Permanent hybrid) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new EchoingDecay()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player2, 0, hybrid.getId());
    }
}
