package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.f.Food;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.y.YgraEaterOfAll;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MotivatedPony.class, GrizzlyBears.class, Food.class})
class MotivatedPonyTest extends BaseCardTest {

    @Test
    void boostsAttackingCreaturesOnly() {
        Permanent pony = addCreatureReady(player1, new MotivatedPony());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent nonAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponent = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, pony)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, pony)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, nonAttacker)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, opponent)).isEqualTo(2);
    }

    @Test
    void foodEntryUntapsAndAddsAdditionalBoostToAttackers() {
        Permanent pony = addCreatureReady(player1, new MotivatedPony());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent nonAttacker = addCreatureReady(player1, new GrizzlyBears());
        harness.enterBattlefieldAndReturn(player1, new Food());

        declareAttackers(List.of(0, 1));
        assertThat(pony.isTapped()).isTrue();
        assertThat(attacker.isTapped()).isTrue();
        resolveAllTriggers();

        assertThat(pony.isTapped()).isFalse();
        assertThat(attacker.isTapped()).isFalse();
        assertThat(gqs.getEffectivePower(gd, pony)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, pony)).isEqualTo(6);
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, nonAttacker)).isEqualTo(2);
    }

    @Test
    void foodEnteringAfterAttackStillQualifiesAtResolution() {
        Permanent pony = addCreatureReady(player1, new MotivatedPony());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.enterBattlefieldAndReturn(player1, new Food());
        resolveAllTriggers();

        assertThat(pony.isTapped()).isFalse();
        assertThat(pony.isAttacking()).isTrue();
        assertThat(gqs.getEffectivePower(gd, pony)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, pony)).isEqualTo(6);
    }

    @Test
    void opponentsFoodDoesNotQualify() {
        Permanent pony = addCreatureReady(player1, new MotivatedPony());
        addCreatureReady(player2, new GrizzlyBears());
        harness.enterBattlefieldAndReturn(player2, new Food());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(pony.isTapped()).isTrue();
        assertThat(gqs.getEffectivePower(gd, pony)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, pony)).isEqualTo(4);
    }

    @Test
    void sacrificedFoodStillQualifies() {
        Permanent pony = addCreatureReady(player1, new MotivatedPony());
        addCreatureReady(player2, new GrizzlyBears());
        harness.enterBattlefieldAndReturn(player1, new Food());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(pony.isTapped()).isFalse();
        assertThat(pony.isAttacking()).isTrue();
        assertThat(gqs.getEffectivePower(gd, pony)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, pony)).isEqualTo(6);
    }

    @Test
    @CardUsed({MotivatedPony.class, YgraEaterOfAll.class})
    @DisplayName("Counts itself when it entered as a Food this turn")
    void countsItsOwnEntryAsAFood() {
        harness.addToBattlefield(player1, new YgraEaterOfAll());
        Permanent pony = harness.enterBattlefieldAndReturn(player1, new MotivatedPony());

        declareAttackers(List.of(1));
        resolveAllTriggers();

        assertThat(pony.isTapped()).isFalse();
        assertThat(gqs.getEffectivePower(gd, pony)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, pony)).isEqualTo(6);
    }
}
