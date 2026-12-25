package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.c.ChiseiHeartOfOceans;
import com.github.laxika.magicalvibes.cards.c.CivicGardener;
import com.github.laxika.magicalvibes.cards.d.DazzlingTheaterPropRoom;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LochMare;
import com.github.laxika.magicalvibes.cards.m.MoxiteRefinery;
import com.github.laxika.magicalvibes.cards.n.NestingGrounds;
import com.github.laxika.magicalvibes.cards.q.QuilledGreatwurm;
import com.github.laxika.magicalvibes.cards.r.RenderInert;
import com.github.laxika.magicalvibes.cards.s.SoulDiviner;
import com.github.laxika.magicalvibes.cards.v.VampireHexmage;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FearOfSleepParalysis.class, DazzlingTheaterPropRoom.class, GloriousAnthem.class, GrizzlyBears.class,
        VampireHexmage.class, NestingGrounds.class, ChiseiHeartOfOceans.class, SoulDiviner.class, LochMare.class,
        MoxiteRefinery.class, RenderInert.class, FalcoSparaPactweaver.class, CivicGardener.class,
        QuilledGreatwurm.class})
class FearOfSleepParalysisTest extends BaseCardTest {

    @Test
    void tapsAndStunsUpToOneCreatureWhenAnEnchantmentEnters() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GloriousAnthem()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(1);
    }

    @Test
    void tapsAndStunsUpToOneCreatureWhenARoomIsFullyUnlocked() {
        harness.setHand(player1, List.of(new DazzlingTheaterPropRoom()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();
        Permanent room = gd.playerBattlefields.get(player1.getId()).getFirst();

        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.unlockRoomDoor(player1, 0, 1);
        harness.passBothPriorities();

        assertThat(room.isRoomFullyUnlocked()).isTrue();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(1);
    }

    @Test
    void tapsAndStunsAChosenCreatureWhenItEnters() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new FearOfSleepParalysis()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(1);
    }

    @Test
    void enteringCreatureCanAddAStunCounterToAnAlreadyTappedFriendlyCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        creature.tap();
        creature.setCounterCount(CounterType.STUN, 1);
        harness.setHand(player1, List.of(new FearOfSleepParalysis()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castCreature(player1, 0, creature.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(creature.isTapped()).isTrue();
        assertThat(creature.getCounterCount(CounterType.STUN)).isEqualTo(2);
    }

    @Test
    void opponentsStunCountersRemainThroughRepeatedUntapSteps() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new FearOfSleepParalysis());
        creature.tap();
        creature.setCounterCount(CounterType.STUN, 1);

        harness.performUntapStep(player2);
        harness.performUntapStep(player2);

        assertThat(creature.isTapped()).isTrue();
        assertThat(creature.getCounterCount(CounterType.STUN)).isEqualTo(1);
    }

    @Test
    void controllersStunCountersAreRemovedNormally() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new FearOfSleepParalysis());
        creature.tap();
        creature.setCounterCount(CounterType.STUN, 1);

        harness.performUntapStep(player1);

        assertThat(creature.isTapped()).isTrue();
        assertThat(creature.getCounterCount(CounterType.STUN)).isZero();

        harness.performUntapStep(player1);

        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("\"Remove all counters\" leaves the stun counters of a permanent an opponent controls")
    void removeAllCountersLeavesOpponentsStunCounters() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        addCreatureReady(player2, new VampireHexmage());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        bears.setCounterCount(CounterType.STUN, 1);
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.activateAbility(player2, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(1);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A stun counter on a permanent an opponent controls can't be moved (Fear of Sleep Paralysis ruling)")
    void opponentsStunCounterCantBeMoved() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        addCreatureReady(player2, new NestingGrounds());
        Permanent stunned = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent destination = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        stunned.setCounterCount(CounterType.STUN, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.activateAbilityWithMultiTargets(player2, 0, 1, List.of(stunned.getId(), destination.getId()));
        harness.passBothPriorities();

        assertThat(stunned.getCounterCount(CounterType.STUN)).isEqualTo(1);
        assertThat(destination.getCounterCount(CounterType.STUN)).isZero();
    }

    @Test
    @DisplayName("A locked stun counter can't pay an upkeep \"remove a counter\" cost, so Chisei is sacrificed")
    void lockedStunCounterCantPayAResolutionCost() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        harness.addToBattlefield(player2, new ChiseiHeartOfOceans());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        bears.setCounterCount(CounterType.STUN, 1);

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertNotOnBattlefield(player2, "Chisei, Heart of Oceans");
        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A locked stun counter can't pay an activation cost of removing a counter from a permanent you control")
    void lockedStunCounterCantPayAControlledPermanentActivationCost() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        addCreatureReady(player2, new SoulDiviner());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        bears.setCounterCount(CounterType.STUN, 1);
        preparePlayer2MainPhase();

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(1);
    }

    @Test
    @DisplayName("\"Remove a counter from this creature\" removes another kind, never the locked stun counter")
    void sourceCounterCostSkipsTheLockedStunCounter() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        Permanent lochMare = addCreatureReady(player2, new LochMare());
        lochMare.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        lochMare.setCounterCount(CounterType.STUN, 1);
        preparePlayer2MainPhase();
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.activateAbility(player2, 0, 0, null, null);

        assertThat(lochMare.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
        assertThat(lochMare.getCounterCount(CounterType.STUN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A locked stun counter can't pay \"remove X counters from an artifact or creature you control\"")
    void lockedStunCounterCantPayAVariableCounterCost() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        Permanent refinery = harness.addToBattlefieldAndReturn(player2, new MoxiteRefinery());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        bears.setCounterCount(CounterType.STUN, 1);
        preparePlayer2MainPhase();
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 0, 1, refinery.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(1);
    }

    @Test
    @DisplayName("\"Remove up to five counters\" offers no locked stun counter to remove")
    void removeUpToCountersOffersNoLockedStunCounter() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        bears.setCounterCount(CounterType.STUN, 2);
        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(new RenderInert()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.BLACK, 3);

        harness.castSorcery(player2, 0, bears.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(2);
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A locked stun counter can't pay Falco Spara's \"remove a counter from a creature you control\" cast cost")
    void lockedStunCounterCantPayALibraryTopCastCounterCost() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        harness.enterBattlefieldAndReturn(player2, new FalcoSparaPactweaver());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        bears.setCounterCount(CounterType.STUN, 1);
        Card spell = new CivicGardener();
        harness.setLibrary(player2, List.of(spell));
        preparePlayer2MainPhase();
        harness.addMana(player2, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player2, List.of(bears.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(1);
        assertThat(gd.playerDecks.get(player2.getId()).getFirst()).isSameAs(spell);
    }

    @Test
    @DisplayName("Falco Spara's cast cost removes the other kind without offering the locked stun counter")
    void libraryTopCastCounterCostSkipsTheLockedStunCounter() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        harness.addToBattlefield(player2, new FalcoSparaPactweaver());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        bears.setCounterCount(CounterType.STUN, 1);
        bears.setCounterCount(CounterType.TIME, 1);
        harness.setLibrary(player2, List.of(new CivicGardener()));
        preparePlayer2MainPhase();
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castFromLibraryTop(player2, List.of(bears.getId()));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(1);
        assertThat(bears.getCounterCount(CounterType.TIME)).isZero();
        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Locked stun counters can't pay Quilled Greatwurm's graveyard cast cost")
    void lockedStunCountersCantPayAGraveyardCastCounterCost() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        bears.setCounterCount(CounterType.STUN, 6);
        harness.setGraveyard(player2, List.of(new QuilledGreatwurm()));
        preparePlayer2MainPhase();
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.castFromGraveyardWithCounterCost(player2, 0, sixTimes(bears)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(6);
        harness.assertInGraveyard(player2, "Quilled Greatwurm");
    }

    @Test
    @DisplayName("Quilled Greatwurm's graveyard cast cost removes other counters, never the locked stun counter")
    void graveyardCastCounterCostSkipsTheLockedStunCounter() {
        harness.addToBattlefield(player1, new FearOfSleepParalysis());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        bears.setCounterCount(CounterType.STUN, 1);
        bears.setCounterCount(CounterType.TIME, 6);
        harness.setGraveyard(player2, List.of(new QuilledGreatwurm()));
        preparePlayer2MainPhase();
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        harness.castFromGraveyardWithCounterCost(player2, 0, sixTimes(bears));

        assertThat(bears.getCounterCount(CounterType.TIME)).isZero();
        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
    }

    private static List<UUID> sixTimes(Permanent permanent) {
        return Collections.nCopies(6, permanent.getId());
    }

    private void preparePlayer2MainPhase() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
