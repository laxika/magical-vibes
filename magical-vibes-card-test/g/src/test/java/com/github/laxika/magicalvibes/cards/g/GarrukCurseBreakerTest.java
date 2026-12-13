package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GarrukCurseBreaker.class, CrawWurm.class, GrizzlyBears.class, Forest.class})
class GarrukCurseBreakerTest extends BaseCardTest {

    @Test
    @DisplayName("Draws a card when a creature you control with power 4 or greater enters")
    void drawsOnBigCreatureEntering() {
        addReadyGarruk(5);
        harness.setHand(player1, List.of(new CrawWurm()));
        harness.addMana(player1, ManaColor.GREEN, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Doesn't draw when a creature with power less than 4 enters")
    void noDrawOnSmallCreature() {
        addReadyGarruk(5);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("+2 untaps up to two target lands, one target is enough")
    void plusTwoUntapsUpToTwoLands() {
        Permanent garruk = addReadyGarruk(5);
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        forest.tap();

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(forest.getId()));
        harness.passBothPriorities();

        assertThat(forest.isTapped()).isFalse();
        assertThat(garruk.getCounterCount(CounterType.LOYALTY)).isEqualTo(7);
    }

    @Test
    @DisplayName("-3 creates a 4/4 Beast token with trample")
    void minusThreeCreatesBeast() {
        Permanent garruk = addReadyGarruk(5);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        Permanent beast = findPermanent(player1, "Beast");
        assertThat(gqs.getEffectivePower(gd, beast)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, beast)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, beast, Keyword.TRAMPLE)).isTrue();
        assertThat(garruk.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("-4: creatures attacking an opponent get +2/+2 and trample, others don't")
    void minusFourBoostsAttackers() {
        addReadyGarruk(5);
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent stayer = addCreatureReady(player1, new GrizzlyBears());

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            assertThat(gd.stack).hasSize(1);
            resolveAllTriggers();
        });

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, stayer)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, stayer, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("-4 boost wears off at end of turn")
    void minusFourBoostWearsOff() {
        addReadyGarruk(5);
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            resolveAllTriggers();
        });

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("-4 doesn't trigger when an opponent attacks you")
    void minusFourIgnoresAttacksOnYou() {
        addReadyGarruk(5);
        Permanent oppAttacker = addCreatureReady(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(player2, List.of(0));
            assertThat(gd.stack).isEmpty();
        });

        assertThat(gqs.getEffectivePower(gd, oppAttacker)).isEqualTo(2);
    }

    private Permanent addReadyGarruk(int loyalty) {
        Permanent perm = harness.addToBattlefieldAndReturn(player1, new GarrukCurseBreaker());
        perm.setCounterCount(CounterType.LOYALTY, loyalty);
        perm.setSummoningSick(false);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of());
        return perm;
    }
}
