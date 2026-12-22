package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BronzeSable;
import com.github.laxika.magicalvibes.cards.d.DoomBlade;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.OrnithopterOfParadise;
import com.github.laxika.magicalvibes.cards.z.ZabazTheGlimmerwasp;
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

@CardUsed({ArcboundWhelp.class, BronzeSable.class, DoomBlade.class, GrizzlyBears.class, OrnithopterOfParadise.class, ZabazTheGlimmerwasp.class})
class ArcboundWhelpTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with two +1/+1 counters")
    void entersWithTwoPlusOnePlusOneCounters() {
        Permanent whelp = castWhelp();

        assertThat(whelp.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("The red ability gives +1/+0 for each activation")
    void redAbilityStacks() {
        Permanent whelp = castWhelp();
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, whelp)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, whelp)).isEqualTo(2);
    }

    @Test
    @DisplayName("The red ability's boost lasts until end of turn")
    void redAbilityBoostsUntilEndOfTurn() {
        Permanent whelp = castWhelp();
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, whelp)).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, whelp)).isZero();
    }

    @Test
    @DisplayName("Modular counts the +1/+1 counters it had when -1/-1 counters reduce its toughness to 0")
    void modularCountsPlusCountersWhenMinusCountersKillIt() {
        Permanent whelp = addCreatureReady(player1, new ArcboundWhelp());
        whelp.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        whelp.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 2);
        Permanent bronzeSable = addCreatureReady(player1, new BronzeSable());

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Arcbound Whelp");
        chooseModularTarget(bronzeSable, true);

        assertThat(bronzeSable.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Modular does nothing when there is no artifact creature to target")
    void modularWithoutLegalTargetDoesNothing() {
        Permanent whelp = addCreatureReady(player1, new ArcboundWhelp());
        whelp.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        destroyWhelp(whelp);

        harness.assertInGraveyard(player1, "Arcbound Whelp");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular may put its counters on an artifact creature but can't target a nonartifact creature")
    void modularDeathMayMoveCountersToAnArtifactCreature() {
        Permanent whelp = addCreatureReady(player1, new ArcboundWhelp());
        whelp.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent bronzeSable = addCreatureReady(player1, new BronzeSable());

        destroyWhelp(whelp);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(bronzeSable.getId()).doesNotContain(bears.getId());

        harness.handlePermanentChosen(player1, bronzeSable.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(bronzeSable.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Declining modular puts no counters on the target")
    void modularCanBeDeclined() {
        Permanent recipient = prepareModularTarget(false, 2);
        chooseModularTarget(recipient, false);
        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular can put every counter it had on an opponent's artifact creature, without Zabaz's extra counter")
    void modularCanTargetAnOpponentsArtifactCreature() {
        Permanent recipient = prepareModularTarget(true, 4);
        chooseModularTarget(recipient, true);
        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Zabaz adds one counter to modular's triggered ability but not to the counters it enters with")
    void zabazAddsOneToModularCountersButNotEntryCounters() {
        Permanent recipient = prepareModularTarget(false, 2);
        chooseModularTarget(recipient, true);
        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Modular's prompt describes +1/+1 counters")
    void modularPromptDescribesPlusOnePlusOneCounters() {
        Permanent recipient = prepareModularTarget(false, 2);
        harness.handlePermanentChosen(player1, recipient.getId());
        harness.passBothPriorities();
        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice.description().renderPublic()).contains("+1/+1").doesNotContain("-1/-1");
    }

    private Permanent prepareModularTarget(boolean opponentControlsRecipient, int counters) {
        harness.castFromHand(player1, new ZabazTheGlimmerwasp(), "{1}");
        harness.passBothPriorities();
        Permanent whelp = castWhelp();
        assertThat(whelp.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        whelp.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, counters);
        Permanent recipient = addCreatureReady(opponentControlsRecipient ? player2 : player1,
                new OrnithopterOfParadise());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.activateAbility(player1, 0, 0, null, whelp.getId());
        harness.passBothPriorities();
        return recipient;
    }

    private void chooseModularTarget(Permanent recipient, boolean accept) {
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(recipient.getId());
        harness.handlePermanentChosen(player1, recipient.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, accept);
    }
    private Permanent castWhelp() {
        harness.castFromHand(player1, new ArcboundWhelp(), "{3}{R}");
        harness.passBothPriorities();
        return findPermanent(player1, "Arcbound Whelp");
    }

    private void destroyWhelp(Permanent whelp) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new DoomBlade()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player2, 0, whelp.getId());
    }
}
