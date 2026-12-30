package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.a.AkromasWill;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.NantukoBlightcutter;
import com.github.laxika.magicalvibes.cards.o.ObsidianAcolyte;
import com.github.laxika.magicalvibes.cards.s.StrengthOfIsolation;
import com.github.laxika.magicalvibes.cards.s.StrengthOfLunacy;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

@CardUsed({CephalidSnitch.class, NantukoBlightcutter.class, StrengthOfLunacy.class,
        StrengthOfIsolation.class, CabalCoffers.class, ObsidianAcolyte.class, GrizzlyBears.class, AkromasWill.class, CrownOfAwe.class})
class CephalidSnitchTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing Cephalid Snitch removes the target's black protection")
    void removesBlackProtection() {
        harness.addToBattlefield(player1, new CephalidSnitch());
        Permanent blightcutter = harness.addToBattlefieldAndReturn(player2, new NantukoBlightcutter());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new StrengthOfIsolation());
        aura.setAttachedTo(blightcutter.getId());

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, blightcutter, CardColor.BLACK)).isTrue();

        harness.activateAbility(player1, 0, null, blightcutter.getId());
        harness.assertInGraveyard(player1, "Cephalid Snitch");
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, blightcutter, CardColor.BLACK)).isTrue();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Cephalid Snitch");
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, blightcutter, CardColor.BLACK)).isFalse();
    }

    @Test
    @DisplayName("The target regains black protection at end of turn")
    void protectionReturnsAtEndOfTurn() {
        harness.addToBattlefield(player1, new CephalidSnitch());
        Permanent blightcutter = harness.addToBattlefieldAndReturn(player2, new NantukoBlightcutter());

        harness.activateAbility(player1, 0, null, blightcutter.getId());
        harness.passBothPriorities();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, blightcutter, CardColor.BLACK)).isFalse();

        harness.passUntil(TurnStep.END_STEP);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, blightcutter, CardColor.BLACK)).isFalse();
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, blightcutter, CardColor.BLACK)).isTrue();
    }

    @Test
    @DisplayName("A later black protection grant overrides the loss until end of turn")
    void laterProtectionGrantRestoresProtection() {
        harness.addToBattlefield(player1, new CephalidSnitch());
        Permanent blightcutter = harness.addToBattlefieldAndReturn(player2, new NantukoBlightcutter());

        harness.activateAbility(player1, 0, null, blightcutter.getId());
        harness.passBothPriorities();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, blightcutter, CardColor.BLACK)).isFalse();

        Permanent aura = harness.addToBattlefieldAndReturn(player2, new StrengthOfIsolation());
        aura.setAttachedTo(blightcutter.getId());

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, blightcutter, CardColor.BLACK)).isTrue();
    }

    @Test
    @DisplayName("The ability cannot target a noncreature permanent")
    void cannotTargetNoncreature() {
        harness.addToBattlefield(player1, new CephalidSnitch());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new CabalCoffers());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Removing black protection leaves protection from white intact")
    void preservesProtectionFromOtherColors() {
        harness.addToBattlefield(player1, new CephalidSnitch());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new CephalidSnitch());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new StrengthOfLunacy());
        aura.setAttachedTo(target.getId());

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.WHITE)).isTrue();
        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.WHITE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.BLACK)).isFalse();
        harness.assertOnBattlefield(player2, "Strength of Lunacy");
    }

    @Test
    @DisplayName("A creature without protection from black is a legal target")
    void canTargetOwnCreatureWithoutProtection() {
        harness.addToBattlefield(player1, new CephalidSnitch());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new CephalidSnitch());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Cephalid Snitch");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target).hasSize(1);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.BLACK)).isFalse();
    }

    @Test
    @DisplayName("Protection from black granted until end of turn before the loss is lost, granted after it is kept")
    void grantsUntilEndOfTurnApplyInTimestampOrder() {
        harness.addToBattlefield(player1, new CephalidSnitch());
        harness.addToBattlefield(player1, new ObsidianAcolyte());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 1, null, target.getId());
        harness.passBothPriorities();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.BLACK)).isTrue();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.BLACK)).isFalse();
        assertThat(gqs.computeStaticBonus(gd, target).grantedEffects()).isEmpty();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.BLACK)).isTrue();
    }

    @Test
    @DisplayName("Protection from each color granted after the loss includes black")
    void laterProtectionFromEachColorIncludesBlack() {
        harness.addToBattlefield(player1, new CephalidSnitch());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new AkromasWill()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castModalInstantWithModes(player1, 0, 1, 2, new int[]{1}, List.of());
        harness.passBothPriorities();

        for (CardColor color : CardColor.values()) {
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, color)).as(color.name()).isTrue();
        }
    }

    @Test
    @DisplayName("Protection from black and from red are two abilities (CR 702.16g): only the one from black is lost")
    void losesOnlyTheBlackPartOfAGrantedProtection() {
        harness.addToBattlefield(player1, new CephalidSnitch());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        Permanent crown = harness.addToBattlefieldAndReturn(player1, new CrownOfAwe());
        crown.setAttachedTo(target.getId());

        harness.activateAbility(player1, 2, null, null);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Crown of Awe");
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.BLACK)).isTrue();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.BLACK)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.RED)).isTrue();
    }
}
