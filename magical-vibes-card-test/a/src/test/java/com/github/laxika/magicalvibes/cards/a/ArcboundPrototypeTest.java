package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BronzeSable;
import com.github.laxika.magicalvibes.cards.d.DarksteelIngot;
import com.github.laxika.magicalvibes.cards.e.EchoingTruth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InstillInfection;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcboundPrototype.class, Assassinate.class, BronzeSable.class, DarksteelIngot.class,
        EchoingTruth.class, GrizzlyBears.class, InstillInfection.class, Oxidize.class})
class ArcboundPrototypeTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with two +1/+1 counters")
    void entersWithTwoPlusOnePlusOneCounters() {
        harness.castFromHand(player1, new ArcboundPrototype(), "{1}{W}");
        harness.passBothPriorities();

        Permanent prototype = findPermanent(player1, "Arcbound Prototype");
        assertThat(prototype.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("When it dies, its controller may put its +1/+1 counters on target artifact creature")
    void modularMayPutItsCountersOnTargetArtifactCreature() {
        Permanent prototype = addCreatureReady(player1, new ArcboundPrototype());
        prototype.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        prototype.tap();
        Permanent bronzeSable = addCreatureReady(player1, new BronzeSable());

        destroyPrototype(prototype.getId());

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(bronzeSable.getId());

        harness.handlePermanentChosen(player1, bronzeSable.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(bronzeSable.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Modular can't target a nonartifact creature, and declining puts no counters on the target")
    void modularCannotTargetNonArtifactCreature() {
        Permanent prototype = addCreatureReady(player1, new ArcboundPrototype());
        prototype.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        prototype.tap();
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent bronzeSable = addCreatureReady(player1, new BronzeSable());

        destroyPrototype(prototype.getId());

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(bronzeSable.getId()).doesNotContain(bears.getId());

        harness.handlePermanentChosen(player1, bronzeSable.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(bronzeSable.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The modular prompt describes +1/+1 counters")
    void modularChoiceDescribesPlusOnePlusOneCounters() {
        Permanent prototype = addCreatureReady(player1, new ArcboundPrototype());
        prototype.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        prototype.tap();
        Permanent recipient = harness.enterBattlefieldAndReturn(player1, new ArcboundPrototype());

        destroyPrototype(prototype.getId());
        harness.handlePermanentChosen(player1, recipient.getId());
        harness.passBothPriorities();

        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        String description = choice.description().renderPublic();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(description).contains("+1/+1").doesNotContain("-1/-1");
    }

    @Test
    @DisplayName("Modular puts every +1/+1 counter it died with on an opponent's artifact creature")
    void modularTransfersAllCountersToOpponentsArtifactCreature() {
        Permanent prototype = addCreatureReady(player1, new ArcboundPrototype());
        prototype.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);
        prototype.tap();
        Permanent recipient = harness.enterBattlefieldAndReturn(player2, new ArcboundPrototype());

        destroyPrototype(prototype.getId());

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(recipient.getId());
        harness.handlePermanentChosen(player1, recipient.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(7);
        harness.assertInGraveyard(player1, "Arcbound Prototype");
    }

    @Test
    @DisplayName("Modular puts no counters on the target when it died without counters")
    void modularWithNoCountersDoesNotAddCountersToRecipient() {
        addCreatureReady(player1, new ArcboundPrototype());
        Permanent recipient = harness.enterBattlefieldAndReturn(player1, new ArcboundPrototype());

        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.handlePermanentChosen(player1, recipient.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.assertInGraveyard(player1, "Arcbound Prototype");
    }

    @Test
    @DisplayName("Modular asks for nothing when there is no artifact creature to target")
    void deathWithoutLegalArtifactCreatureTargetDoesNotRequireChoice() {
        addCreatureReady(player1, new ArcboundPrototype());
        addCreatureReady(player1, new GrizzlyBears());

        harness.runStateBasedActions();
        harness.inMutationScope(() -> harness.getTriggeredAbilityQueueService().beginStackDoorChoices(gd));

        harness.assertInGraveyard(player1, "Arcbound Prototype");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.pendingInteractions).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Modular can't target a noncreature artifact")
    void modularCannotTargetNoncreatureArtifact() {
        Permanent prototype = addCreatureReady(player1, new ArcboundPrototype());
        prototype.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        prototype.tap();
        Permanent ingot = harness.addToBattlefieldAndReturn(player1, new DarksteelIngot());
        Permanent bronzeSable = addCreatureReady(player1, new BronzeSable());

        destroyPrototype(prototype.getId());

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(bronzeSable.getId()).doesNotContain(ingot.getId());
    }

    @Test
    @DisplayName("Modular counts the +1/+1 counter left when a second -1/-1 counter kills it")
    void modularCountsRemainingCountersWhenKilledByMinusOneCounters() {
        Permanent prototype = addCreatureReady(player1, new ArcboundPrototype());
        prototype.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent bronzeSable = addCreatureReady(player1, new BronzeSable());

        harness.setHand(player2, List.of(new InstillInfection()));
        harness.addMana(player2, ManaColor.BLACK, 4);
        harness.castAndResolveInstant(player2, 0, prototype.getId());

        harness.assertOnBattlefield(player1, "Arcbound Prototype");
        assertThat(prototype.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(prototype.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();

        harness.setHand(player2, List.of(new InstillInfection()));
        harness.addMana(player2, ManaColor.BLACK, 4);
        harness.castAndResolveInstant(player2, 0, prototype.getId());

        harness.assertInGraveyard(player1, "Arcbound Prototype");
        harness.handlePermanentChosen(player1, bronzeSable.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(bronzeSable.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(bronzeSable.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular does nothing when its target is destroyed in response")
    void modularDoesNothingWhenTargetIsDestroyedInResponse() {
        Permanent prototype = addCreatureReady(player1, new ArcboundPrototype());
        prototype.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        prototype.tap();
        Permanent target = addCreatureReady(player1, new BronzeSable());
        Permanent other = addCreatureReady(player2, new BronzeSable());

        destroyPrototype(prototype.getId());
        harness.handlePermanentChosen(player1, target.getId());
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player2, List.of(new Oxidize()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player2, 0, target.getId());
        harness.assertInGraveyard(player1, "Bronze Sable");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular does not trigger when it is returned to its owner's hand")
    void modularDoesNotTriggerWhenReturnedToHand() {
        Permanent prototype = addCreatureReady(player1, new ArcboundPrototype());
        prototype.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent bronzeSable = addCreatureReady(player1, new BronzeSable());
        harness.setHand(player2, List.of(new EchoingTruth()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player2, 0, prototype.getId());

        harness.assertInHand(player1, "Arcbound Prototype");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(bronzeSable.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void destroyPrototype(UUID prototypeId) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Assassinate()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player2, 0, prototypeId);
    }
}
