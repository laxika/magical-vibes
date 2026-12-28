package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MonicaRambeau.class, PhotonLivingLight.class, GrizzlyBears.class, Shock.class})
class MonicaRambeauTest extends BaseCardTest {

    @Test
    void transformsByPayingItsAbilityCostAtSorcerySpeed() {
        Permanent monica = addMonica(player1, false);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(monica.isTransformed()).isTrue();
        assertThat(monica.getCard()).isInstanceOf(PhotonLivingLight.class);
    }

    @Test
    void frontFaceProwessBoostsItForANoncreatureSpell() {
        Permanent monica = addMonica(player1, false);
        int powerBefore = gqs.getEffectivePower(gd, monica);
        int toughnessBefore = gqs.getEffectiveToughness(gd, monica);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, monica)).isEqualTo(powerBefore + 1);
        assertThat(gqs.getEffectiveToughness(gd, monica)).isEqualTo(toughnessBefore + 1);
    }

    @Test
    void backFaceProwessAndCounterTriggerAffectTheCorrectCreatures() {
        Permanent monica = addMonica(player1, true);
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        int photonPowerBefore = gqs.getEffectivePower(gd, monica);

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, monica)).isEqualTo(photonPowerBefore + 1);
        assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(monica.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void backFaceAbilitiesDoNotTriggerForCreatureSpells() {
        Permanent monica = addMonica(player1, true);
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        int photonPowerBefore = gqs.getEffectivePower(gd, monica);

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, monica)).isEqualTo(photonPowerBefore);
        assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(monica.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void frontFaceDoesNotTriggerForCreatureSpells() {
        Permanent monica = addMonica(player1, false);
        int powerBefore = gqs.getEffectivePower(gd, monica);
        int toughnessBefore = gqs.getEffectiveToughness(gd, monica);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, monica)).isEqualTo(powerBefore);
        assertThat(gqs.getEffectiveToughness(gd, monica)).isEqualTo(toughnessBefore);
    }

    @Test
    void neitherFaceTriggersForAnOpponentsNoncreatureSpell() {
        Permanent monica = addMonica(player1, false);
        Permanent photon = addMonica(player2, true);
        Permanent bear = addCreatureReady(player2, new GrizzlyBears());
        int photonPowerBefore = gqs.getEffectivePower(gd, photon);
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, photon)).isEqualTo(photonPowerBefore);
        assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        int monicaPowerAfterOwnSpell = gqs.getEffectivePower(gd, monica);
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, player1.getId());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, monica)).isEqualTo(monicaPowerAfterOwnSpell);
        assertThat(monica.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void backFaceCountersAllOtherControlledCreaturesAndCountersSurviveCleanup() {
        Permanent photon = addMonica(player1, true);
        Permanent firstBear = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondBear = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingBear = addCreatureReady(player2, new GrizzlyBears());
        int powerBefore = gqs.getEffectivePower(gd, photon);
        int toughnessBefore = gqs.getEffectiveToughness(gd, photon);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(firstBear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(secondBear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(opposingBear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(photon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, photon)).isEqualTo(powerBefore);
        assertThat(gqs.getEffectiveToughness(gd, photon)).isEqualTo(toughnessBefore);
        assertThat(firstBear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(secondBear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void frontFaceProwessExpiresAtEndOfTurn() {
        Permanent monica = addMonica(player1, false);
        int powerBefore = gqs.getEffectivePower(gd, monica);
        int toughnessBefore = gqs.getEffectiveToughness(gd, monica);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();
        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, monica)).isEqualTo(powerBefore);
        assertThat(gqs.getEffectiveToughness(gd, monica)).isEqualTo(toughnessBefore);
    }

    @Test
    void cannotTransformOutsideItsControllersMainPhase() {
        Permanent monica = addMonica(player1, false);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(monica.isTransformed()).isFalse();
    }

    @Test
    void cannotTransformWhileASpellIsOnTheStack() {
        Permanent monica = addMonica(player1, false);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castInstant(player1, 0, player2.getId());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(monica.isTransformed()).isFalse();
        resolveAllTriggers();
    }

    private Permanent addMonica(Player player, boolean transformed) {
        MonicaRambeau card = new MonicaRambeau();
        Permanent permanent = addCreatureReady(player, card);
        if (transformed) {
            permanent.setTransformed(true);
            permanent.setCard(card.getBackFaceCard());
        }
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return permanent;
    }

}
