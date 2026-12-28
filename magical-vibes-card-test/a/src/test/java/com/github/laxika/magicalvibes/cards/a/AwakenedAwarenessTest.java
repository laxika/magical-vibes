package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.c.CoilingStalker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JukaiTrainee;
import com.github.laxika.magicalvibes.cards.m.Maro;
import com.github.laxika.magicalvibes.cards.m.MobilizerMech;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.RepelTheVile;
import com.github.laxika.magicalvibes.cards.t.TamiyosSafekeeping;
import com.github.laxika.magicalvibes.cards.t.TezzeretBetrayerOfFlesh;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AwakenedAwareness.class, FountainOfYouth.class, GrizzlyBears.class, Plains.class,
        CoilingStalker.class, TamiyosSafekeeping.class, TezzeretBetrayerOfFlesh.class, Maro.class,
        MobilizerMech.class, JukaiTrainee.class, RepelTheVile.class})
class AwakenedAwarenessTest extends BaseCardTest {

    @Test
    @DisplayName("With X equal to 0 the enchanted creature is 1/1 and gets no counters")
    void zeroXStillSetsBasePowerAndToughness() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new CoilingStalker());
        harness.setHand(player1, List.of(new AwakenedAwareness()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).targetId(creature.getId()).build());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(1);
        harness.assertOnBattlefield(player1, "Awakened Awareness");
    }

    @Test
    @DisplayName("The counters are put on a creature that gained hexproof in response to the trigger")
    void countersArePlacedDespiteHexproofGainedInResponseToTrigger() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new CoilingStalker());
        harness.setHand(player1, List.of(new AwakenedAwareness()));
        harness.setHand(player2, List.of(new TamiyosSafekeeping()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player2, ManaColor.GREEN, 1);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(3).targetId(creature.getId()).build());
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(1);

        harness.castAndResolveInstant(player2, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);
    }

    @Test
    @DisplayName("When Awakened Awareness enters, it puts X counters on the enchanted creature")
    void putsXCountersOnEnchantedCreature() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new AwakenedAwareness()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(3).targetId(bears.getId()).build());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(4);
    }

    @Test
    @DisplayName("Awakened Awareness can enchant an artifact and put counters on it")
    void canEnchantArtifact() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());

        harness.setHand(player1, List.of(new AwakenedAwareness()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(2).targetId(artifact.getId()).build());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(artifact.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.isCreature(gd, artifact)).isFalse();
    }

    @Test
    @DisplayName("Awakened Awareness cannot enchant a land")
    void cannotEnchantLand() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Plains());

        harness.setHand(player1, List.of(new AwakenedAwareness()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).targetId(land.getId()).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an artifact or creature");
    }

    @Test
    @DisplayName("Overwrites an earlier effect that set the enchanted creature's base power and toughness")
    void overwritesEarlierBasePowerAndToughness() {
        Permanent tezzeret = addCreatureReady(player1, new TezzeretBetrayerOfFlesh());
        tezzeret.setCounterCount(CounterType.LOYALTY, 4);
        Permanent artifact = addCreatureReady(player1, new FountainOfYouth());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 0, 1, null, artifact.getId());
        harness.passBothPriorities();
        assertPowerAndToughness(artifact, 4, 4);

        castAwakenedAwareness(artifact, 2);
        resolveAllTriggers();

        assertThat(artifact.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertPowerAndToughness(artifact, 3, 3);
    }

    @Test
    @DisplayName("A later effect that sets base power and toughness overwrites Awakened Awareness")
    void laterBasePowerAndToughnessWins() {
        Permanent tezzeret = addCreatureReady(player1, new TezzeretBetrayerOfFlesh());
        tezzeret.setCounterCount(CounterType.LOYALTY, 4);
        Permanent artifact = addCreatureReady(player1, new FountainOfYouth());
        castAwakenedAwareness(artifact, 2);
        resolveAllTriggers();

        harness.activateAbility(player1, 0, 1, null, artifact.getId());
        harness.passBothPriorities();

        assertPowerAndToughness(artifact, 6, 6);
    }

    @Test
    @DisplayName("Overwrites power and toughness set by the enchanted creature's characteristic-defining ability")
    void overwritesCharacteristicDefiningPowerAndToughness() {
        Permanent maro = addCreatureReady(player2, new Maro());
        harness.setHand(player2, List.of(new Plains(), new Plains(), new Plains(), new Plains()));
        assertPowerAndToughness(maro, 4, 4);

        castAwakenedAwareness(maro, 0);
        resolveAllTriggers();

        assertPowerAndToughness(maro, 1, 1);
    }

    @Test
    @DisplayName("An enchanted Vehicle has base power and toughness 1/1 when it becomes a creature later")
    void enchantedVehicleIsOneOneWhenCrewedLater() {
        Permanent vehicle = addCreatureReady(player1, new MobilizerMech());
        addCreatureReady(player1, new JukaiTrainee());
        addCreatureReady(player1, new JukaiTrainee());
        castAwakenedAwareness(vehicle, 2);
        resolveAllTriggers();
        assertThat(gqs.isCreature(gd, vehicle)).isFalse();

        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(gqs.isCreature(gd, vehicle)).isTrue();
        assertPowerAndToughness(vehicle, 3, 3);
    }

    @Test
    @DisplayName("A damaged creature is destroyed before the counters are put on it")
    void damagedCreatureDiesBeforeCountersArePlaced() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        bears.setMarkedDamage(1);

        castAwakenedAwareness(bears, 3);
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Awakened Awareness");
    }

    @Test
    @DisplayName("The counters are still put on the last enchanted permanent if the Aura leaves in response")
    void countersArePlacedAfterAuraLeavesInResponse() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new RepelTheVile()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        castAwakenedAwareness(bears, 3);
        harness.passBothPriorities();

        harness.castInstant(player2, 0, 1, harness.getPermanentId(player1, "Awakened Awareness"));
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Awakened Awareness");
        assertPowerAndToughness(bears, 2, 2);
        resolveAllTriggers();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertPowerAndToughness(bears, 5, 5);
    }

    private void castAwakenedAwareness(Permanent target, int x) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new AwakenedAwareness()));
        harness.addMana(player1, ManaColor.BLUE, 2 + x);
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(x).targetId(target.getId()).build());
    }

    private void assertPowerAndToughness(Permanent permanent, int power, int toughness) {
        assertThat(gqs.getEffectivePower(gd, permanent)).isEqualTo(power);
        assertThat(gqs.getEffectiveToughness(gd, permanent)).isEqualTo(toughness);
    }
}
