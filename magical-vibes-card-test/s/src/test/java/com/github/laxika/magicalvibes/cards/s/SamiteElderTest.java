package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.a.AlphaKavu;
import com.github.laxika.magicalvibes.cards.c.CavernHarpy;
import com.github.laxika.magicalvibes.cards.l.LashknifeBarrier;
import com.github.laxika.magicalvibes.cards.m.ManaCylix;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SamiteElder.class, AlphaKavu.class, CavernHarpy.class, LashknifeBarrier.class, ManaCylix.class})
class SamiteElderTest extends BaseCardTest {

    @Test
    @DisplayName("Grants your creatures protection from the target permanent's colors")
    void grantsProtectionFromTargetPermanentColors() {
        Permanent elder = addCreatureReady(player1, new SamiteElder());
        Permanent kavu = addCreatureReady(player1, new AlphaKavu());
        Permanent opponentKavu = addCreatureReady(player2, new AlphaKavu());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(elder), null, kavu.getId());
        harness.passBothPriorities();

        Permanent lateKavu = addCreatureReady(player1, new AlphaKavu());

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, elder, CardColor.GREEN)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.GREEN)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.RED)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, opponentKavu, CardColor.GREEN)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, lateKavu, CardColor.GREEN)).isFalse();
    }

    @Test
    @DisplayName("Grants protection from every color of a multicolored target permanent")
    void grantsProtectionFromAllColorsOfMulticoloredTarget() {
        Permanent elder = addCreatureReady(player1, new SamiteElder());
        Permanent kavu = addCreatureReady(player1, new AlphaKavu());
        Permanent harpy = addCreatureReady(player1, new CavernHarpy());
        Permanent opponentKavu = addCreatureReady(player2, new AlphaKavu());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(elder), null, harpy.getId());
        harness.passBothPriorities();

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, elder, CardColor.BLUE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, elder, CardColor.BLACK)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, elder, CardColor.WHITE)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.BLUE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.BLACK)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, harpy, CardColor.BLUE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, opponentKavu, CardColor.BLUE)).isFalse();
    }

    @Test
    @DisplayName("Can target a noncreature permanent but grants protection only to creatures")
    void grantsProtectionOnlyToCreatures() {
        Permanent elder = addCreatureReady(player1, new SamiteElder());
        Permanent kavu = addCreatureReady(player1, new AlphaKavu());
        Permanent barrier = harness.addToBattlefieldAndReturn(player1, new LashknifeBarrier());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(elder), null, barrier.getId());
        harness.passBothPriorities();

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, elder, CardColor.WHITE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.WHITE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, barrier, CardColor.WHITE)).isFalse();
    }

    @Test
    @DisplayName("Does not grant protection when the target permanent has no colors")
    void grantsNoProtectionFromColorlessTarget() {
        Permanent elder = addCreatureReady(player1, new SamiteElder());
        Permanent kavu = addCreatureReady(player1, new AlphaKavu());
        Permanent cylix = harness.addToBattlefieldAndReturn(player1, new ManaCylix());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(elder), null, cylix.getId());
        harness.passBothPriorities();

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, elder, CardColor.WHITE)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, elder, CardColor.BLUE)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.WHITE)).isFalse();
    }

    @Test
    @DisplayName("Can target only a permanent you control")
    void cannotTargetOpponentPermanent() {
        Permanent elder = addCreatureReady(player1, new SamiteElder());
        Permanent opponentKavu = addCreatureReady(player2, new AlphaKavu());

        assertThatThrownBy(() -> harness.activateAbility(
                player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(elder),
                null,
                opponentKavu.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a permanent you control");
    }

    @Test
    @DisplayName("Protection expires at end of turn")
    void protectionExpiresAtEndOfTurn() {
        Permanent elder = addCreatureReady(player1, new SamiteElder());
        Permanent kavu = addCreatureReady(player1, new AlphaKavu());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(elder), null, kavu.getId());
        harness.passBothPriorities();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, elder, CardColor.GREEN)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, elder, CardColor.GREEN)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.GREEN)).isFalse();
    }

    @Test
    @DisplayName("Can target itself and pays its tap cost")
    void canTargetItself() {
        Permanent elder = addCreatureReady(player1, new SamiteElder());
        Permanent kavu = addCreatureReady(player1, new AlphaKavu());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(elder), null, elder.getId());
        assertThat(elder.isTapped()).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.WHITE)).isFalse();
        harness.passBothPriorities();

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, elder, CardColor.WHITE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.WHITE)).isTrue();
    }

    @Test
    @DisplayName("Includes creatures that enter while the ability is on the stack")
    void includesCreaturesEnteringBeforeResolution() {
        Permanent elder = addCreatureReady(player1, new SamiteElder());
        Permanent barrier = harness.addToBattlefieldAndReturn(player1, new LashknifeBarrier());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(elder), null, barrier.getId());
        Permanent kavu = harness.enterBattlefieldAndReturn(player1, new AlphaKavu());
        harness.passBothPriorities();

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.WHITE)).isTrue();
    }

    @Test
    @DisplayName("Grants no protection when the target returns to hand in response")
    void grantsNoProtectionWhenTargetLeavesBeforeResolution() {
        Permanent elder = addCreatureReady(player1, new SamiteElder());
        Permanent kavu = addCreatureReady(player1, new AlphaKavu());
        Permanent harpy = addCreatureReady(player1, new CavernHarpy());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(elder), null, harpy.getId());
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(harpy), null, null);
        harness.passBothPriorities();
        harness.assertInHand(player1, "Cavern Harpy");
        harness.passBothPriorities();

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, elder, CardColor.BLUE)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, elder, CardColor.BLACK)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.BLUE)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.BLACK)).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The colors are fixed as the ability resolves: the target changing color later changes nothing")
    void laterColorChangeDoesNotMatter() {
        addCreatureReady(player1, new SamiteElder());
        Permanent kavu = addCreatureReady(player1, new AlphaKavu());

        harness.activateAbility(player1, 0, null, kavu.getId());
        harness.passBothPriorities();
        gd.addEffectOnPermanent("Test", null, player1.getId(),
                BecomeColorsEffect.of(CardColor.BLUE, Subjects.target(), Duration.UNTIL_END_OF_TURN), kavu.getId(),
                Duration.UNTIL_END_OF_TURN);

        assertThat(gqs.getEffectiveColors(gd, kavu)).containsExactly(CardColor.BLUE);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.GREEN)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, kavu, CardColor.BLUE)).isFalse();
    }
}
