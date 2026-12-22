package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarksteelGargoyle;
import com.github.laxika.magicalvibes.cards.e.EchoingTruth;
import com.github.laxika.magicalvibes.cards.o.Oxidize;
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

@CardUsed({ArcboundStinger.class, AuriokGlaivemaster.class, DarksteelGargoyle.class, EchoingTruth.class,
        Oxidize.class})
class ArcboundStingerTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with one +1/+1 counter")
    void entersWithOnePlusOneCounter() {
        harness.castFromHand(player1, new ArcboundStinger(), "{2}");
        harness.passBothPriorities();

        Permanent stinger = findPermanent(player1, "Arcbound Stinger");
        assertThat(stinger.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Modular may put its counter on target artifact creature when it dies")
    void modularMayPutItsCounterOnTargetArtifactCreatureWhenItDies() {
        Permanent stinger = addCreatureReady(player1, new ArcboundStinger());
        stinger.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroyStinger(stinger);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Modular can't target a nonartifact creature, and declining it puts no counter on the target")
    void modularCannotTargetNonArtifactCreature() {
        Permanent stinger = addCreatureReady(player1, new ArcboundStinger());
        stinger.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent nonArtifactCreature = addCreatureReady(player1, new AuriokGlaivemaster());
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroyStinger(stinger);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId())
                .doesNotContain(nonArtifactCreature.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular can put its counter on an opponent's artifact creature")
    void modularCanPutItsCounterOnOpponentsArtifactCreature() {
        Permanent stinger = addCreatureReady(player1, new ArcboundStinger());
        stinger.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent gargoyle = addCreatureReady(player2, new DarksteelGargoyle());

        destroyStinger(stinger);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Modular triggers when it dies without counters and then puts none on the target")
    void modularTriggersWhenItHasNoCounters() {
        addCreatureReady(player1, new ArcboundStinger());
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        harness.runStateBasedActions();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PermanentChoice.class);
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular counts every +1/+1 counter it had as it died and adds to the target's own counters")
    void modularTransfersAllCountersPresentAtDeath() {
        Permanent stinger = addCreatureReady(player1, new ArcboundStinger());
        stinger.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        gargoyle.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        destroyStinger(stinger);
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Arcbound Stinger");
        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
    }

    @Test
    @DisplayName("Modular offers no choice when there is no artifact creature to target")
    void modularDoesNotOfferChoiceWithoutLegalArtifactCreatureTarget() {
        Permanent stinger = addCreatureReady(player1, new ArcboundStinger());
        stinger.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent glaivemaster = addCreatureReady(player1, new AuriokGlaivemaster());

        destroyStinger(stinger);

        harness.assertInGraveyard(player1, "Arcbound Stinger");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(glaivemaster.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The modular prompt describes +1/+1 counters")
    void modularPromptDescribesPlusOneCounters() {
        Permanent stinger = addCreatureReady(player1, new ArcboundStinger());
        stinger.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroyStinger(stinger);
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();

        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice.description().renderPublic()).contains("+1/+1").doesNotContain("-1/-1");
        harness.handleMayAbilityChosen(player1, false);
    }

    @Test
    @DisplayName("Modular counts the +1/+1 counter it had when a -1/-1 counter reduces its toughness to 0")
    void modularCountsPlusCounterWhenMinusCounterKillsIt() {
        Permanent stinger = addCreatureReady(player1, new ArcboundStinger());
        stinger.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        stinger.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Arcbound Stinger");

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gargoyle.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular doesn't trigger when it is returned to its owner's hand")
    void modularDoesNotTriggerWhenReturnedToHand() {
        Permanent stinger = addCreatureReady(player1, new ArcboundStinger());
        stinger.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        returnToHand(stinger);

        harness.assertInHand(player1, "Arcbound Stinger");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular doesn't resolve when its target has left the battlefield")
    void modularDoesNotResolveWhenItsTargetLeftInResponse() {
        Permanent stinger = addCreatureReady(player1, new ArcboundStinger());
        stinger.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent otherStinger = addCreatureReady(player1, new ArcboundStinger());
        otherStinger.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroyStinger(stinger);
        harness.handlePermanentChosen(player1, gargoyle.getId());

        returnToHand(gargoyle);
        harness.assertInHand(player1, "Darksteel Gargoyle");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(otherStinger.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private void returnToHand(Permanent permanent) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new EchoingTruth()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player2, 0, permanent.getId());
    }

    private void destroyStinger(Permanent stinger) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Oxidize()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player2, 0, stinger.getId());
    }
}
