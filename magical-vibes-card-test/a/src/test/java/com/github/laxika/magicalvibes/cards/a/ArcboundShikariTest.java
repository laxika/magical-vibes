package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BronzeSable;
import com.github.laxika.magicalvibes.cards.c.CorpsejackMenace;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.l.LiquimetalTorque;
import com.github.laxika.magicalvibes.cards.u.UnholyHeat;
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

@CardUsed({ArcboundShikari.class, BronzeSable.class, GrizzlyBears.class, Assassinate.class, LiquimetalTorque.class,
        UnholyHeat.class, CorpsejackMenace.class, HardenedScales.class})
class ArcboundShikariTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with two +1/+1 counters and puts one on each other artifact creature you control")
    void entersWithTwoCountersAndCountersOtherArtifactCreatures() {
        Permanent artifactCreature = harness.addToBattlefieldAndReturn(player1, new BronzeSable());
        Permanent nonartifactCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentArtifactCreature = harness.addToBattlefieldAndReturn(player2, new BronzeSable());
        harness.castFromHand(player1, new ArcboundShikari(), "{1}{R}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent shikari = findPermanent(player1, "Arcbound Shikari");
        assertThat(shikari.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(artifactCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(nonartifactCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(opponentArtifactCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("When it dies, its controller may put its +1/+1 counters on target artifact creature")
    void modularMayPutItsCountersOnTargetArtifactCreature() {
        Permanent shikari = addCreatureReady(player1, new ArcboundShikari());
        shikari.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        shikari.tap();
        Permanent artifactCreature = addCreatureReady(player1, new BronzeSable());
        Permanent nonartifactCreature = addCreatureReady(player1, new GrizzlyBears());

        destroyShikari(shikari);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(artifactCreature.getId())
                .doesNotContain(nonartifactCreature.getId());

        harness.handlePermanentChosen(player1, artifactCreature.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(artifactCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    private void destroyShikari(Permanent shikari) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Assassinate()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player2, 0, shikari.getId());
    }

    private void castUnholyHeat(Permanent target) {
        harness.setHand(player2, List.of(new UnholyHeat()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, target.getId());
    }

    @Test
    @DisplayName("Has its own counters before the enters ability resolves, which skips itself and noncreature artifacts")
    void entryCountersArePresentBeforeTriggerAndNoncreatureArtifactsAreExcluded() {
        Permanent otherShikari = addCreatureReady(player1, new ArcboundShikari());
        otherShikari.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new LiquimetalTorque());

        harness.castFromHand(player1, new ArcboundShikari(), "{1}{R}{W}");
        harness.passBothPriorities();

        Permanent enteringShikari = findPermanents(player1, "Arcbound Shikari").getLast();
        assertThat(enteringShikari.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(otherShikari.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.passBothPriorities();

        assertThat(enteringShikari.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(otherShikari.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(artifact.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Declining modular as it resolves puts no counters on the target")
    void modularCanBeDeclinedAfterChoosingATarget() {
        Permanent shikari = addCreatureReady(player1, new ArcboundShikari());
        shikari.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        shikari.tap();
        Permanent target = addCreatureReady(player1, new ArcboundShikari());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        destroyShikari(shikari);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        String description = gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)
                .description().renderPublic();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.assertInGraveyard(player1, "Arcbound Shikari");
        assertThat(description).contains("+1/+1").doesNotContain("-1/-1");
    }

    @Test
    @DisplayName("Modular can put every +1/+1 counter it died with on an opponent's artifact creature")
    void modularCanGiveAllCountersAtDeathToAnOpponentsArtifactCreature() {
        Permanent shikari = addCreatureReady(player1, new ArcboundShikari());
        shikari.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);
        shikari.tap();
        Permanent target = addCreatureReady(player2, new ArcboundShikari());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        destroyShikari(shikari);
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(target.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(7);
    }

    @Test
    @DisplayName("First strike kills a 2/2 blocker before it deals damage")
    void firstStrikeKillsBlockerBeforeItCanDealDamage() {
        Permanent shikari = addCreatureReady(player1, new ArcboundShikari());
        shikari.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(shikari);
        assertThat(shikari.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Killed in response to its enters ability, modular resolves first and the enters ability still resolves")
    void entersAbilityStillResolvesWhenShikariDiesInResponse() {
        Permanent artifactCreature = harness.addToBattlefieldAndReturn(player1, new BronzeSable());
        harness.castFromHand(player1, new ArcboundShikari(), "{1}{R}{W}");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        castUnholyHeat(findPermanent(player1, "Arcbound Shikari"));
        harness.assertInGraveyard(player1, "Arcbound Shikari");
        harness.handlePermanentChosen(player1, artifactCreature.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(artifactCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);

        resolveAllTriggers();

        assertThat(artifactCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("The enters ability also counts an artifact creature that arrived after it triggered")
    void entersAbilityFindsArtifactCreaturesAsItResolves() {
        harness.castFromHand(player1, new ArcboundShikari(), "{1}{R}{W}");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        Permanent lateArrival = harness.addToBattlefieldAndReturn(player1, new BronzeSable());

        harness.passBothPriorities();

        assertThat(lateArrival.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Modular asks for nothing when there is no artifact creature to target")
    void modularWithoutALegalTargetAsksForNothing() {
        Permanent shikari = addCreatureReady(player1, new ArcboundShikari());
        shikari.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        shikari.tap();
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent torque = harness.addToBattlefieldAndReturn(player1, new LiquimetalTorque());

        destroyShikari(shikari);

        harness.assertInGraveyard(player1, "Arcbound Shikari");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(torque.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Modular does nothing when its target dies in response")
    void modularDoesNothingWhenItsTargetDiesInResponse() {
        Permanent shikari = addCreatureReady(player1, new ArcboundShikari());
        shikari.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        shikari.tap();
        Permanent target = addCreatureReady(player1, new BronzeSable());
        Permanent other = addCreatureReady(player2, new BronzeSable());

        destroyShikari(shikari);
        harness.handlePermanentChosen(player1, target.getId());
        castUnholyHeat(target);
        harness.assertInGraveyard(player1, "Bronze Sable");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The target's controller chooses the order of Corpsejack Menace and Hardened Scales for modular's counters")
    void controllerOrdersReplacementsOfModularCounters() {
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent shikari = addCreatureReady(player1, new ArcboundShikari());
        shikari.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        shikari.tap();
        Permanent target = addCreatureReady(player1, new BronzeSable());

        destroyShikari(shikari);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        // The options are numbered in battlefield order: Hardened Scales is the second.
        harness.handleListChoice(player1, "2");

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
    }
}
