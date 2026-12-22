package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CrazedGoblin;
import com.github.laxika.magicalvibes.cards.d.DarksteelGargoyle;
import com.github.laxika.magicalvibes.cards.d.DarksteelPendant;
import com.github.laxika.magicalvibes.cards.e.EchoingTruth;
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

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcboundRavager.class, CrazedGoblin.class, DarksteelGargoyle.class,
        DarksteelPendant.class, EchoingTruth.class, InstillInfection.class, Oxidize.class})
class ArcboundRavagerTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with one +1/+1 counter")
    void entersWithOnePlusOneCounter() {
        harness.setHand(player1, List.of(new ArcboundRavager()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent ravager = findPermanent(player1, "Arcbound Ravager");
        assertThat(ravager.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Sacrificing an artifact puts a +1/+1 counter on it, and only artifacts can be sacrificed")
    void sacrificingAnArtifactPutsACounterOnRavager() {
        Permanent ravager = addCreatureReady(player1, new ArcboundRavager());
        ravager.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new DarksteelPendant());
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.activateAbility(player1, 0, null, null);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(artifact.getId(), ravager.getId())
                .doesNotContain(goblin.getId());

        harness.handlePermanentChosen(player1, artifact.getId());
        harness.passBothPriorities();

        assertThat(ravager.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(artifact);
    }

    @Test
    @DisplayName("Modular may put its counters on target artifact creature when it dies")
    void modularMayPutItsCountersOnTargetArtifactCreatureWhenItDies() {
        Permanent ravager = addCreatureReady(player1, new ArcboundRavager());
        ravager.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());
        Permanent pendant = harness.addToBattlefieldAndReturn(player1, new DarksteelPendant());

        destroyRavager(ravager);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId())
                .doesNotContain(goblin.getId(), pendant.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Modular can put its counters on an opponent's artifact creature")
    void modularCanPutItsCountersOnAnOpponentsArtifactCreature() {
        Permanent ravager = addCreatureReady(player1, new ArcboundRavager());
        ravager.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player2, new DarksteelGargoyle());

        destroyRavager(ravager);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Modular puts no counters when its controller declines")
    void modularMayBeDeclined() {
        Permanent ravager = addCreatureReady(player1, new ArcboundRavager());
        ravager.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroyRavager(ravager);

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular triggers even when it died without counters")
    void modularTriggersWhenItHasNoCounters() {
        Permanent ravager = addCreatureReady(player1, new ArcboundRavager());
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
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ravager.getCard());
    }

    @Test
    @DisplayName("The sacrifice is paid on activation and can't use an opponent's artifact")
    void sacrificeIsPaidBeforeResolutionAndCannotUseOpposingArtifacts() {
        Permanent ravager = addCreatureReady(player1, new ArcboundRavager());
        ravager.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent pendant = harness.addToBattlefieldAndReturn(player1, new DarksteelPendant());
        Permanent opposingPendant = harness.addToBattlefieldAndReturn(player2, new DarksteelPendant());

        harness.activateAbility(player1, 0, null, null);
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).doesNotContain(opposingPendant.getId());
        harness.handlePermanentChosen(player1, pendant.getId());

        harness.assertInGraveyard(player1, "Darksteel Pendant");
        assertThat(ravager.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.passBothPriorities();
        assertThat(ravager.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingPendant);
    }

    @Test
    @DisplayName("Sacrificing itself moves only the counters it had when it died")
    void sacrificingItselfTransfersOnlyTheCountersItHadAtDeath() {
        Permanent ravager = addCreatureReady(player1, new ArcboundRavager());
        ravager.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, ravager.getId());
        harness.assertInGraveyard(player1, "Arcbound Ravager");
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        harness.assertNotOnBattlefield(player1, "Arcbound Ravager");
    }

    @Test
    @DisplayName("Modular adds to the target's existing counters and ignores other kinds of counters")
    void modularAddsToExistingCountersWithoutCopyingOtherCounterTypes() {
        Permanent ravager = addCreatureReady(player1, new ArcboundRavager());
        ravager.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        ravager.setCounterCount(CounterType.CHARGE, 2);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        gargoyle.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        destroyRavager(ravager);
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gargoyle.getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @DisplayName("Modular asks for nothing when there is no artifact creature to target")
    void dyingWithoutAnArtifactCreatureTargetDoesNotRequireAChoice() {
        Permanent ravager = addCreatureReady(player1, new ArcboundRavager());
        ravager.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        addCreatureReady(player1, new CrazedGoblin());
        harness.addToBattlefield(player1, new DarksteelPendant());

        destroyRavager(ravager);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Arcbound Ravager");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Modular counts the +1/+1 counters it had when a -1/-1 counter killed it")
    void modularCountsCountersWhenKilledByMinusOneCounter() {
        Permanent ravager = addCreatureReady(player1, new ArcboundRavager());
        ravager.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new InstillInfection()));
        harness.addMana(player2, ManaColor.BLACK, 4);

        harness.castAndResolveInstant(player2, 0, ravager.getId());

        harness.assertInGraveyard(player1, "Arcbound Ravager");
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gargoyle.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular does not trigger when it is returned to its owner's hand")
    void modularDoesNotTriggerWhenReturnedToHand() {
        Permanent ravager = addCreatureReady(player1, new ArcboundRavager());
        ravager.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        harness.setHand(player2, List.of(new EchoingTruth()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player2, 0, ravager.getId());

        harness.assertInHand(player1, "Arcbound Ravager");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular does not count the counter of an activation that had not resolved when it died")
    void modularIgnoresUnresolvedActivation() {
        Permanent ravager = addCreatureReady(player1, new ArcboundRavager());
        ravager.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        Permanent pendant = harness.addToBattlefieldAndReturn(player1, new DarksteelPendant());

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, pendant.getId());
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player2, List.of(new Oxidize()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player2, 0, ravager.getId());
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.assertInGraveyard(player1, "Arcbound Ravager");
    }

    @Test
    @DisplayName("Modular does nothing when its target is sacrificed in response")
    void modularDoesNothingWhenItsTargetIsSacrificedInResponse() {
        Permanent first = addCreatureReady(player1, new ArcboundRavager());
        first.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent second = addCreatureReady(player1, new ArcboundRavager());
        second.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, first.getId());
        harness.handlePermanentChosen(player1, second.getId());

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, second.getId());
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertNotOnBattlefield(player1, "Arcbound Ravager");
    }

    private void destroyRavager(Permanent ravager) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Oxidize()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player2, 0, ravager.getId());
    }
}
