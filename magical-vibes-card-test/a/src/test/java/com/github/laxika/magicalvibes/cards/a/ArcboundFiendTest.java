package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CrazedGoblin;
import com.github.laxika.magicalvibes.cards.c.ChitteringRats;
import com.github.laxika.magicalvibes.cards.c.CorpsejackMenace;
import com.github.laxika.magicalvibes.cards.d.DarksteelGargoyle;
import com.github.laxika.magicalvibes.cards.e.EchoingTruth;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.o.Oxidize;
import com.github.laxika.magicalvibes.cards.s.Solemnity;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcboundFiend.class, ArcboundWorker.class, CrazedGoblin.class, ChitteringRats.class,
        CorpsejackMenace.class, DarksteelGargoyle.class, EchoingTruth.class, HardenedScales.class, Oxidize.class, Solemnity.class})
class ArcboundFiendTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with three +1/+1 counters")
    void entersWithThreePlusOnePlusOneCounters() {
        harness.setHand(player1, List.of(new ArcboundFiend()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent fiend = findPermanent(player1, "Arcbound Fiend");
        assertThat(fiend.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("The upkeep ability may move a +1/+1 counter from an opponent's creature onto it")
    void upkeepMayMoveCounterFromTargetCreatureOntoFiend() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent goblin = addCreatureReady(player2, new CrazedGoblin());
        goblin.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        advanceToUpkeep(player1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, goblin.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(fiend.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Declining the upkeep ability moves no counter")
    void upkeepMayBeDeclined() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());
        goblin.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, goblin.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(fiend.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("The upkeep ability may target a creature without counters and then does nothing")
    void upkeepMayMoveCounterButDoesNothingWhenTargetHasNone() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, goblin.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(fiend.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Modular may put its counters on any player's artifact creature but not on a nonartifact creature")
    void modularMayPutCountersOnTargetArtifactCreature() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player2, new DarksteelGargoyle());
        Permanent goblin = addCreatureReady(player1, new CrazedGoblin());

        destroyFiend(fiend);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(gargoyle.getId()).doesNotContain(goblin.getId());

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Declining modular puts no counters on the target")
    void modularMayBeDeclined() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroyFiend(fiend);

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A creature that is neither black nor an artifact can't block it")
    void fearPreventsNonblackNonartifactCreatureFromBlocking() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent goblin = addCreatureReady(player2, new CrazedGoblin());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(goblin),
                gd.playerBattlefields.get(player1.getId()).indexOf(fiend)))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot block Arcbound Fiend (fear)");
    }

    @Test
    @DisplayName("An artifact creature can block it")
    void fearAllowsArtifactCreatureToBlock() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player2, new DarksteelGargoyle());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(gargoyle),
                gd.playerBattlefields.get(player1.getId()).indexOf(fiend))));

        assertThat(gargoyle.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("The upkeep ability removes no counter when Arcbound Fiend can't have counters put on it")
    void upkeepDoesNotRemoveCounterWhenFiendCannotReceiveIt() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent goblin = addCreatureReady(player2, new CrazedGoblin());
        goblin.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addToBattlefield(player1, new Solemnity());

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, goblin.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(fiend.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Targeting itself with the upkeep ability keeps its counters when counters can't be put on it")
    void upkeepTargetingItselfDoesNotRemoveCounterUnderSolemnity() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.addToBattlefield(player1, new Solemnity());

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, fiend.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(fiend.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("The upkeep ability doesn't trigger during an opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(fiend.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Modular counts every +1/+1 counter it had as it died")
    void modularUsesAllCountersPresentAtDeath() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        destroyFiend(fiend);
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
    }

    @Test
    @DisplayName("A black nonartifact creature can block it")
    void fearAllowsBlackNonartifactCreatureToBlock() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent rats = addCreatureReady(player2, new ChitteringRats());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(rats),
                gd.playerBattlefields.get(player1.getId()).indexOf(fiend))));

        assertThat(rats.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("The upkeep ability moves only one of several +1/+1 counters")
    void upkeepMovesOnlyOneCounter() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent goblin = addCreatureReady(player2, new CrazedGoblin());
        goblin.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, goblin.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(fiend.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Moving the last +1/+1 counter off a 0/0 creature puts that creature into the graveyard")
    void upkeepMovingLastCounterKillsZeroToughnessCreature() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent worker = addCreatureReady(player2, new ArcboundWorker());
        worker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, worker.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(fiend.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        harness.assertNotOnBattlefield(player2, "Arcbound Worker");
        harness.assertInGraveyard(player2, "Arcbound Worker");
    }

    @Test
    @DisplayName("The upkeep ability removes no counter when Arcbound Fiend left the battlefield in response")
    void upkeepDoesNotRemoveCounterWhenFiendLeftInResponse() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent goblin = addCreatureReady(player2, new CrazedGoblin());
        goblin.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, goblin.getId());
        harness.setHand(player2, List.of(new EchoingTruth()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, fiend.getId());
        harness.assertInHand(player1, "Arcbound Fiend");

        resolveAllTriggers();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.stack).isEmpty();
        assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Modular counts the +1/+1 counters it had when -1/-1 counters reduce its toughness to 0")
    void modularCountsPlusCountersWhenMinusCountersKillIt() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        fiend.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());

        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Arcbound Fiend");

        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("The target's controller chooses the order of Corpsejack Menace and Hardened Scales for modular's counters")
    void controllerOrdersReplacementsOfModularCounters() {
        Permanent fiend = addCreatureReady(player1, new ArcboundFiend());
        fiend.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent gargoyle = addCreatureReady(player1, new DarksteelGargoyle());
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.addToBattlefield(player1, new HardenedScales());

        destroyFiend(fiend);
        harness.handlePermanentChosen(player1, gargoyle.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        // The options are numbered in battlefield order: Hardened Scales is the second.
        harness.handleListChoice(player1, "2");

        assertThat(gargoyle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(8);
    }

    private void destroyFiend(Permanent fiend) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Oxidize()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player2, 0, fiend.getId());
    }
}
