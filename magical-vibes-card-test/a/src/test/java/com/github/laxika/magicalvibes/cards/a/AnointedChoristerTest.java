package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.Shock;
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

@CardUsed({AnointedChorister.class, Shock.class})
class AnointedChoristerTest extends BaseCardTest {

    @Test
    @DisplayName("Activating the ability gives +3/+3")
    void abilityBoostsSelf() {
        Permanent chorister = addCreatureReady(player1, new AnointedChorister());
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, chorister)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, chorister)).isEqualTo(4);
    }

    @Test
    @DisplayName("Boost wears off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        Permanent chorister = addCreatureReady(player1, new AnointedChorister());
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, chorister)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, chorister)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot activate without enough mana")
    void cannotActivateWithoutEnoughMana() {
        addCreatureReady(player1, new AnointedChorister());
        harness.addMana(player1, ManaColor.WHITE, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Lifelink gains life from combat damage")
    void lifelinkGainsLifeFromCombatDamage() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent chorister = addCreatureReady(player1, new AnointedChorister());

        declareAttackers(List.of(0));

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
        assertThat(gqs.getEffectivePower(gd, chorister)).isEqualTo(1);
    }

    @Test
    @DisplayName("Multiple activations stack and both expire at end of turn")
    void multipleActivationsStack() {
        Permanent chorister = addCreatureReady(player1, new AnointedChorister());
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 8);

        harness.activateAbility(player1, 0, null, null);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, chorister)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, chorister)).isEqualTo(7);

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, chorister)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, chorister)).isEqualTo(1);
    }

    @Test
    @DisplayName("Ability requires white mana even with enough total mana")
    void cannotActivateWithoutWhiteMana() {
        addCreatureReady(player1, new AnointedChorister());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("A tapped summoning-sick Chorister can activate its ability")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent chorister = harness.addToBattlefieldAndReturn(player1, new AnointedChorister());
        chorister.setSummoningSick(true);
        chorister.tap();
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, chorister)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, chorister)).isEqualTo(4);
        assertThat(chorister.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Boosted combat damage gains the full amount of life")
    void boostedCombatDamageGainsFourLife() {
        addCreatureReady(player1, new AnointedChorister());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        declareAttackers(List.of(0));

        harness.assertLife(player1, 24);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("The ability boosts only the Chorister that activated it")
    void boostsOnlyTheActivatedChorister() {
        Permanent other = addCreatureReady(player1, new AnointedChorister());
        Permanent activated = addCreatureReady(player1, new AnointedChorister());
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, activated)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, activated)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(1);
    }

    @Test
    @DisplayName("The ability does nothing if the Chorister dies in response, even with another Chorister around")
    void doesNothingWhenChoristerDiesInResponse() {
        Permanent activated = addCreatureReady(player1, new AnointedChorister());
        Permanent other = addCreatureReady(player1, new AnointedChorister());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.activateAbility(player1, 0, null, null);

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, activated.getId());

        harness.assertInGraveyard(player1, "Anointed Chorister");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(other);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(1);
    }
}
