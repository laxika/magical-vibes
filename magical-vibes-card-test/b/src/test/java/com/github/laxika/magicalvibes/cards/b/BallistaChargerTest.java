package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AppetiteForTheUnnatural;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SageOfShailasClaim;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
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

@CardUsed({BallistaCharger.class, SerraAngel.class, GrizzlyBears.class, AppetiteForTheUnnatural.class,
        SageOfShailasClaim.class})
class BallistaChargerTest extends BaseCardTest {

    @Test
    @DisplayName("A crewed Charger attacks and its trigger deals 1 damage to a player")
    void crewingAnimatesBallistaChargerAndAttackTriggerDealsDamageToPlayer() {
        harness.setLife(player2, 20);
        Permanent charger = addCreatureReady(player1, new BallistaCharger());
        Permanent crew = addCreatureReady(player1, new SerraAngel());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.animatedByFloatingEffect(charger.getId())).isTrue();
        assertThat(crew.isTapped()).isTrue();

        declareAttackers(player1, List.of(0));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(13);
    }

    @Test
    @DisplayName("The attack trigger can deal 1 damage to a creature")
    void attackTriggerCanDealDamageToTargetCreature() {
        addCreatureReady(player1, new BallistaCharger());
        addCreatureReady(player1, new SerraAngel());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        declareAttackers(player1, List.of(0));
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("The attack trigger kills a would-be blocker before blockers are declared")
    void attackTriggerKillsPotentialBlockerBeforeBlocks() {
        harness.setLife(player2, 20);
        addCreatureReady(player1, new BallistaCharger());
        addCreatureReady(player1, new SerraAngel());
        Permanent target = addCreatureReady(player2, new SageOfShailasClaim());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        declareAttackers(player1, List.of(0));
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Sage of Shaila's Claim");
        resolveCombat(player1);

        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("The attack trigger still deals damage after the Charger is destroyed in response")
    void attackTriggerDealsDamageAfterChargerIsDestroyed() {
        harness.setLife(player2, 20);
        Permanent charger = addCreatureReady(player1, new BallistaCharger());
        addCreatureReady(player1, new SerraAngel());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        declareAttackers(player1, List.of(0));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.setHand(player2, List.of(new AppetiteForTheUnnatural()));
        harness.addMana(player2, ManaColor.GREEN, 3);
        harness.castAndResolveInstant(player2, 0, charger.getId());

        harness.assertInGraveyard(player1, "Ballista Charger");
        harness.assertLife(player2, 22);

        harness.passBothPriorities();

        harness.assertLife(player2, 21);
    }

    @Test
    @DisplayName("Summoning-sick creatures can combine their power to crew")
    void crewCanCombinePowerOfSummoningSickCreatures() {
        Permanent charger = addCreatureReady(player1, new BallistaCharger());
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        first.setSummoningSick(true);
        second.setSummoningSick(true);

        assertThat(gqs.isCreature(gd, charger)).isFalse();
        harness.activateAbility(player1, 0, null, null);

        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isTrue();
        assertThat(gqs.isCreature(gd, charger)).isFalse();

        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, charger)).isTrue();
    }

    @Test
    @DisplayName("An opponent's creatures can't make up for insufficient crew power")
    void insufficientCrewPowerCannotBePaidWithOpponentsCreatures() {
        Permanent charger = addCreatureReady(player1, new BallistaCharger());
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingCreature = addCreatureReady(player2, new SerraAngel());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough creature power to crew");

        assertThat(ownCreature.isTapped()).isFalse();
        assertThat(opposingCreature.isTapped()).isFalse();
        assertThat(gqs.isCreature(gd, charger)).isFalse();
    }

    @Test
    @DisplayName("A crewed Charger can't tap itself to pay its own crew cost")
    void crewedChargerCannotCrewItself() {
        Permanent charger = addCreatureReady(player1, new BallistaCharger());
        addCreatureReady(player1, new SerraAngel());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, charger)).isTrue();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough creature power to crew");
        assertThat(charger.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A crewed Charger that came under its controller's control this turn can't attack")
    void summoningSickChargerCannotAttack() {
        Permanent charger = addCreatureReady(player1, new BallistaCharger());
        charger.setSummoningSick(true);
        addCreatureReady(player1, new SerraAngel());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, charger)).isTrue();

        assertThatThrownBy(() -> declareAttackers(player1, List.of(0)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(charger.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("The Charger stops being a creature at end of turn")
    void crewAnimationEndsAtEndOfTurn() {
        Permanent charger = addCreatureReady(player1, new BallistaCharger());
        addCreatureReady(player1, new SerraAngel());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, charger)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, charger)).isFalse();
    }
}
