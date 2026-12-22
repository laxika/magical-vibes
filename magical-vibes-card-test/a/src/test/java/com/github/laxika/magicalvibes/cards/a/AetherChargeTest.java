package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BatteringCraghorn;
import com.github.laxika.magicalvibes.cards.e.ElspethKnightErrant;
import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.w.WhipOfErebos;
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

@CardUsed({AetherCharge.class, AvenSoulgazer.class, BatteringCraghorn.class, ElspethKnightErrant.class, FirdochCore.class, Shock.class, WhipOfErebos.class})
class AetherChargeTest extends BaseCardTest {

    @Test
    @DisplayName("A Beast entering under your control may deal 4 damage to an opponent")
    void beastMayDealDamageToOpponent() {
        addCharge();
        harness.castFromHand(player1, new BatteringCraghorn(), "{2}{R}{R}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validIds()).containsExactly(player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("The Beast's damage may be dealt to an opponent's planeswalker")
    void beastMayDealDamageToPlaneswalker() {
        addCharge();
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new ElspethKnightErrant());
        planeswalker.setCounterCount(CounterType.LOYALTY, 5);
        harness.castFromHand(player1, new BatteringCraghorn(), "{2}{R}{R}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, planeswalker.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
    }

    @Test
    @DisplayName("The trigger may target a planeswalker you control")
    void beastMayDealDamageToOwnPlaneswalker() {
        addCharge();
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player1, new ElspethKnightErrant());
        planeswalker.setCounterCount(CounterType.LOYALTY, 5);
        harness.castFromHand(player1, new BatteringCraghorn(), "{2}{R}{R}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validIds()).containsExactlyInAnyOrder(player2.getId(), planeswalker.getId());
        harness.handlePermanentChosen(player1, planeswalker.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Declining the Beast trigger deals no damage")
    void decliningTriggerDealsNoDamage() {
        addCharge();
        harness.castFromHand(player1, new BatteringCraghorn(), "{2}{R}{R}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A non-Beast creature does not trigger Aether Charge")
    void nonBeastDoesNotTrigger() {
        addCharge();
        harness.castFromHand(player1, new AvenSoulgazer(), "{3}{W}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A Beast entering under an opponent's control does not trigger Aether Charge")
    void opponentBeastDoesNotTrigger() {
        addCharge();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, new BatteringCraghorn(), "{2}{R}{R}");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The Beast still deals damage if it leaves before the trigger resolves")
    void beastLeavingDoesNotStopDamage() {
        addCharge();
        harness.castFromHand(player1, new BatteringCraghorn(), "{2}{R}{R}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0,
                harness.getPermanentId(player1, "Battering Craghorn"));
        harness.assertInGraveyard(player1, "Battering Craghorn");
        harness.assertLife(player2, 20);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("A Beast that left before the trigger resolves deals the damage with the lifelink it had as it left")
    void departedBeastDealsDamageWithItsLastKnownLifelink() {
        addCharge();
        harness.addToBattlefield(player1, new WhipOfErebos());
        harness.castFromHand(player1, new BatteringCraghorn(), "{2}{R}{R}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0,
                harness.getPermanentId(player1, "Battering Craghorn"));
        harness.assertInGraveyard(player1, "Battering Craghorn");

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.assertLife(player2, 16);
        harness.assertLife(player1, 24);
    }

    @Test
    @DisplayName("Each Aether Charge triggers independently for the same Beast")
    void multipleChargesTriggerIndependently() {
        addCharge();
        addCharge();
        harness.castFromHand(player1, new BatteringCraghorn(), "{2}{R}{R}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.assertLife(player2, 20);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("A noncreature Beast entering under your control triggers Aether Charge")
    void noncreatureBeastTriggers() {
        addCharge();
        harness.castFromHand(player1, new FirdochCore(), "{3}");
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, findPermanent(player1, "Firdoch Core"))).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("A Beast entering face down doesn't trigger Aether Charge, nor does turning it face up")
    void faceDownBeastDoesNotTrigger() {
        addCharge();
        harness.setHand(player1, List.of(new BatteringCraghorn()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        Permanent craghorn = findPermanent(player1, "Battering Craghorn");
        assertThat(craghorn.isFaceDown()).isTrue();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();

        harness.addMana(player1, ManaColor.RED, 3);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(craghorn));

        assertThat(craghorn.isFaceDown()).isFalse();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 20);
    }

    private void addCharge() {
        harness.addToBattlefield(player1, new AetherCharge());
    }
}
