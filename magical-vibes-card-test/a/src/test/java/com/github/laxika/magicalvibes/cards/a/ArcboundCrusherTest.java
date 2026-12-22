package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CrazedGoblin;
import com.github.laxika.magicalvibes.cards.d.DarksteelGargoyle;
import com.github.laxika.magicalvibes.cards.d.DarksteelPendant;
import com.github.laxika.magicalvibes.cards.e.EchoingTruth;
import com.github.laxika.magicalvibes.cards.i.InstillInfection;
import com.github.laxika.magicalvibes.cards.o.Oxidize;
import com.github.laxika.magicalvibes.cards.r.RoarOfReclamation;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcboundCrusher.class, CrazedGoblin.class, DarksteelGargoyle.class,
        DarksteelPendant.class, EchoingTruth.class, InstillInfection.class, Oxidize.class,
        RoarOfReclamation.class})
class ArcboundCrusherTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with one +1/+1 counter")
    void entersWithOnePlusOneCounter() {
        harness.setHand(player1, List.of(new ArcboundCrusher()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent crusher = findPermanent(player1, "Arcbound Crusher");
        assertThat(crusher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Gets a +1/+1 counter when another artifact enters under any player's control")
    void putsCounterOnItselfWhenAnotherArtifactEntersUnderAnyPlayersControl() {
        Permanent crusher = addCreatureReady(player1, new ArcboundCrusher());
        crusher.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        harness.setHand(player1, List.of(new DarksteelPendant()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        assertThat(crusher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new DarksteelPendant()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castArtifact(player2, 0);
        resolveAllTriggers();

        assertThat(crusher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Does not trigger for its own entry")
    void doesNotTriggerForItsOwnEntry() {
        harness.setHand(player1, List.of(new ArcboundCrusher()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent crusher = findPermanent(player1, "Arcbound Crusher");
        assertThat(crusher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Modular may put its counters on target artifact creature when it dies")
    void modularMayPutItsCountersOnTargetArtifactCreatureWhenItDies() {
        Permanent crusher = addCreatureReady(player1, new ArcboundCrusher());
        crusher.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());

        destroyCrusher(crusher);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId()).doesNotContain(goblin.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Modular can put all its counters on an opponent's artifact creature")
    void modularCanPutAllItsCountersOnAnOpponentsArtifactCreature() {
        Permanent crusher = addCreatureReady(player1, new ArcboundCrusher());
        crusher.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player2, new DarksteelGargoyle());

        destroyCrusher(crusher);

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
        Permanent crusher = addCreatureReady(player1, new ArcboundCrusher());
        crusher.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroyCrusher(crusher);

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular triggers even when it died without counters")
    void modularTriggersEvenWhenItHasNoCounters() {
        addCreatureReady(player1, new ArcboundCrusher());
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
        harness.assertInGraveyard(player1, "Arcbound Crusher");
    }

    @Test
    @DisplayName("Does not trigger when a nonartifact creature enters")
    void doesNotTriggerForANonartifactCreature() {
        Permanent crusher = addCreatureReady(player1, new ArcboundCrusher());
        crusher.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setHand(player1, List.of(new CrazedGoblin()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Crazed Goblin");
        assertThat(crusher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A second Crusher entering triggers the first one but not itself")
    void anotherCrusherTriggersTheExistingCrusherButNotItself() {
        Permanent first = addCreatureReady(player1, new ArcboundCrusher());
        first.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        ArcboundCrusher enteringCard = new ArcboundCrusher();
        harness.setHand(player1, List.of(enteringCard));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent second = findPermanents(player1, "Arcbound Crusher").stream()
                .filter(permanent -> permanent.getCard().getId().equals(enteringCard.getId()))
                .findFirst().orElseThrow();
        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Still gets the counter when the artifact that entered has left the battlefield")
    void artifactEntryTriggerStillResolvesAfterEnteringArtifactLeaves() {
        Permanent crusher = addCreatureReady(player1, new ArcboundCrusher());
        crusher.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setHand(player1, List.of(new DarksteelPendant()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        Permanent pendant = findPermanent(player1, "Darksteel Pendant");
        assertThat(crusher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        harness.setHand(player2, List.of(new EchoingTruth()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, pendant.getId());
        harness.assertInHand(player1, "Darksteel Pendant");
        resolveAllTriggers();

        assertThat(crusher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Modular has no legal target among noncreature artifacts and nonartifact creatures")
    void modularHasNoLegalTargetWhenOnlyANoncreatureArtifactAndNonartifactCreatureRemain() {
        Permanent crusher = addCreatureReady(player1, new ArcboundCrusher());
        crusher.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.addToBattlefield(player1, new DarksteelPendant());
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());

        destroyCrusher(crusher);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Arcbound Crusher");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Tramples over a blocker for the excess combat damage")
    void trampleDealsExcessCombatDamage() {
        harness.setLife(player2, 20);
        Permanent crusher = addCreatureReady(player1, new ArcboundCrusher());
        crusher.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 6);
        Permanent blocker = addCreatureReady(player2, new CrazedGoblin());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.CombatDamageAssignment.class);
        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                blocker.getId(), 1,
                player2.getId(), 5
        ));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
    }

    @Test
    @DisplayName("Triggers for each artifact that enters at the same time as it does")
    void triggersForArtifactsEnteringSimultaneously() {
        harness.setGraveyard(player1, List.of(new DarksteelPendant(), new ArcboundCrusher()));
        harness.setGraveyard(player2, List.of(new DarksteelPendant()));
        harness.setHand(player1, List.of(new RoarOfReclamation()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        resolveAllTriggers();

        Permanent crusher = findPermanent(player1, "Arcbound Crusher");
        assertThat(crusher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Modular counts the +1/+1 counters it had when a -1/-1 counter killed it")
    void modularCountsCountersWhenKilledByMinusOneCounter() {
        Permanent crusher = addCreatureReady(player1, new ArcboundCrusher());
        crusher.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new InstillInfection()));
        harness.addMana(player2, ManaColor.BLACK, 4);

        harness.castAndResolveInstant(player2, 0, crusher.getId());

        harness.assertInGraveyard(player1, "Arcbound Crusher");
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gargoyle.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular does not count the counter of an entry trigger that had not resolved when it died")
    void modularIgnoresUnresolvedArtifactEntryTrigger() {
        Permanent crusher = addCreatureReady(player1, new ArcboundCrusher());
        crusher.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        harness.setHand(player1, List.of(new DarksteelPendant()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player2, List.of(new Oxidize()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player2, 0, crusher.getId());
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Arcbound Crusher");
    }

    @Test
    @DisplayName("Modular does not trigger when it is returned to its owner's hand")
    void modularDoesNotTriggerWhenReturnedToHand() {
        Permanent crusher = addCreatureReady(player1, new ArcboundCrusher());
        crusher.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        harness.setHand(player2, List.of(new EchoingTruth()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player2, 0, crusher.getId());

        harness.assertInHand(player1, "Arcbound Crusher");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void destroyCrusher(Permanent crusher) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Oxidize()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player2, 0, crusher.getId());
    }
}
