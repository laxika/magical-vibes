package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SuppressionField;
import com.github.laxika.magicalvibes.cards.t.TrainingGrounds;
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

@CardUsed({AtalyaSamiteMaster.class, GrizzlyBears.class, Forest.class, Shock.class,
        SuppressionField.class, TrainingGrounds.class})
class AtalyaSamiteMasterTest extends BaseCardTest {

    @Test
    @DisplayName("Prevents X damage to a target creature")
    void preventsDamageToTargetCreature() {
        Permanent atalya = addCreatureReady(player1, new AtalyaSamiteMaster());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateAbility(player1, 0, 0, 3, bears.getId());
        harness.passBothPriorities();

        assertThat(Prevention.next(gd, bears.getId())).isEqualTo(3);
        assertThat(atalya.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Prevents only the next X damage to the target creature")
    void preventsOnlyNextXDamageToTargetCreature() {
        addCreatureReady(player1, new AtalyaSamiteMaster());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateAbility(player1, 0, 0, 3, bears.getId());
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, bears.getId());

        assertThat(bears.getMarkedDamage()).isZero();
        assertThat(Prevention.next(gd, bears.getId())).isEqualTo(1);

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, bears.getId());

        assertThat(bears.getMarkedDamage()).isEqualTo(1);
        assertThat(Prevention.next(gd, bears.getId())).isZero();
    }

    @Test
    @DisplayName("Gains X life with the life mode")
    void gainsXLife() {
        harness.setLife(player1, 10);
        Permanent atalya = addCreatureReady(player1, new AtalyaSamiteMaster());
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, 1, 2, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 12);
        assertThat(atalya.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Spending nonwhite mana on X is illegal")
    void onlyWhiteManaMayBeSpentOnX() {
        addCreatureReady(player1, new AtalyaSamiteMaster());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, 1, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The life mode also requires white mana for X")
    void lifeModeOnlyAllowsWhiteManaForX() {
        addCreatureReady(player1, new AtalyaSamiteMaster());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, 1, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The prevention mode cannot target a noncreature")
    void cannotTargetNoncreature() {
        addCreatureReady(player1, new AtalyaSamiteMaster());
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, 1, forest.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The prevention mode can be activated with X as 0 and then prevents nothing")
    void preventionModeAllowsZeroXWithoutMana() {
        Permanent atalya = addCreatureReady(player1, new AtalyaSamiteMaster());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, 0, 0, bears.getId());
        harness.passBothPriorities();

        assertThat(atalya.isTapped()).isTrue();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, bears.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("The life mode can be activated with X as 0 and then gains no life")
    void lifeModeAllowsZeroXWithoutMana() {
        Permanent atalya = addCreatureReady(player1, new AtalyaSamiteMaster());
        harness.setLife(player1, 10);

        harness.activateAbility(player1, 0, 1, 0, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 10);
        assertThat(atalya.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Nonwhite mana cannot make up for missing white mana on X")
    void nonwhiteManaCannotSupplementWhiteManaForX() {
        Permanent atalya = addCreatureReady(player1, new AtalyaSamiteMaster());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, 2, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(atalya.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The prevention mode cannot target a player")
    void preventionModeCannotTargetAPlayer() {
        addCreatureReady(player1, new AtalyaSamiteMaster());
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, 1, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The ability cannot be activated while Atalya is summoning sick")
    void cannotActivateTapAbilityWhileSummoningSick() {
        harness.addToBattlefield(player1, new AtalyaSamiteMaster());
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, 1, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Unused prevention expires at end of turn")
    void unusedPreventionExpiresAtEndOfTurn() {
        addCreatureReady(player1, new AtalyaSamiteMaster());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.activateAbility(player1, 0, 0, 3, bears.getId());
        harness.passBothPriorities();

        harness.passUntil(player2, TurnStep.UPKEEP);

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, bears.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("A cost increase can be paid with nonwhite mana while X is paid with white mana")
    void costIncreaseIsNotRestrictedToWhiteMana() {
        addCreatureReady(player1, new AtalyaSamiteMaster());
        harness.addToBattlefield(player2, new SuppressionField());
        harness.setLife(player1, 10);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, 1, 2, null);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        harness.assertLife(player1, 12);
    }

    @Test
    @DisplayName("A generic cost reduction lowers the white mana needed for X")
    void costReductionLowersTheManaPaidForX() {
        addCreatureReady(player1, new AtalyaSamiteMaster());
        harness.addToBattlefield(player1, new TrainingGrounds());
        harness.setLife(player1, 10);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, 1, 3, null);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        harness.assertLife(player1, 13);
    }
}
