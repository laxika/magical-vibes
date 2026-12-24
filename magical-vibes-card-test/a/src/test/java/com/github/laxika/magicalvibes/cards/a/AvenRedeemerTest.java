package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvenRedeemer.class, GrizzlyBears.class, HillGiant.class, JaceBeleren.class, Plains.class,
        ProdigalPyromancer.class, Shock.class})
class AvenRedeemerTest extends BaseCardTest {

    @Test
    @DisplayName("Prevents the next 2 damage to a target player")
    void preventsNextTwoDamageToPlayer() {
        Permanent redeemer = addRedeemerReady();
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        assertThat(redeemer.isTapped()).isTrue();

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Prevents the next 2 damage to a target creature")
    void preventsNextTwoDamageToCreature() {
        addRedeemerReady();
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.assertOnBattlefield(player2, "Grizzly Bears");

        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Prevention applies only to the chosen target")
    void preventsDamageOnlyToChosenTarget() {
        addRedeemerReady();
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.castAndResolveInstant(player1, 0, player1.getId());
        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Prevention shield expires at end of turn")
    void preventionExpiresAtEndOfTurn() {
        addRedeemerReady();
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        assertThat(Prevention.next(gd, target.getId())).isEqualTo(2);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(Prevention.next(gd, target.getId())).isZero();
    }

    @Test
    @DisplayName("Cannot target a land")
    void cannotTargetLand() {
        addRedeemerReady();
        Permanent plains = harness.addToBattlefieldAndReturn(player2, new Plains());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, plains.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Unused prevention carries over between damage events")
    void partiallyConsumedShieldPreventsRemainingDamage() {
        addRedeemerReady();
        addCreatureReady(player1, new ProdigalPyromancer());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 1, null, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 20);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Shields from two Redeemers prevent four damage total")
    void multipleShieldsAccumulate() {
        addRedeemerReady();
        addRedeemerReady();
        harness.setHand(player1, List.of(new Shock(), new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 1, null, player2.getId());
        harness.passBothPriorities();

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.assertLife(player2, 20);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Ability resolves after the Redeemer is destroyed in response")
    void sourceLeavingDoesNotStopPrevention() {
        Permanent redeemer = addRedeemerReady();
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.castAndResolveInstant(player1, 0, redeemer.getId());
        harness.assertNotOnBattlefield(player1, "Aven Redeemer");
        harness.passBothPriorities();

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A summoning-sick Redeemer cannot pay the tap cost")
    void cannotActivateWhileSummoningSick() {
        harness.addToBattlefield(player1, new AvenRedeemer());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A tapped Redeemer cannot activate again")
    void cannotActivateWhileTapped() {
        addRedeemerReady();
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Prevents the next 2 damage to a target planeswalker")
    void preventsNextTwoDamageToPlaneswalker() {
        addRedeemerReady();
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, jace.getId());
        harness.passBothPriorities();

        harness.castAndResolveInstant(player1, 0, jace.getId());
        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);

        harness.castAndResolveInstant(player1, 0, jace.getId());
        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
    }

    @Test
    @DisplayName("Prevents only 2 of the combat damage a larger attacker deals to the target player")
    void preventsTwoCombatDamageToPlayer() {
        addRedeemerReady();
        addCreatureReady(player2, new HillGiant());

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();

        declareAttackers(player2, List.of(0));
        resolveCombat(player2);

        harness.assertLife(player1, 19);
    }

    private Permanent addRedeemerReady() {
        return addCreatureReady(player1, new AvenRedeemer());
    }
}
