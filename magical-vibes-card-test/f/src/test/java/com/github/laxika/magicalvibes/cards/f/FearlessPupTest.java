package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FearlessPup.class})
class FearlessPupTest extends BaseCardTest {

    @Test
    @DisplayName("Boast gives Fearless Pup +2/+0 until end of turn")
    void boastBoostsFearlessPup() {
        Permanent pup = addCreatureReady(player1, new FearlessPup());
        CombatHistoryFixtures.creatureAttacked(gd, pup);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, pup)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, pup)).isEqualTo(1);
    }

    @Test
    @DisplayName("Fearless Pup's boast requires it to have attacked this turn")
    void boastRequiresAttack() {
        addCreatureReady(player1, new FearlessPup());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("attacked this turn");
    }

    @Test
    @DisplayName("Fearless Pup's boast can be activated only once each turn")
    void boastOnlyOncePerTurn() {
        Permanent pup = addCreatureReady(player1, new FearlessPup());
        CombatHistoryFixtures.creatureAttacked(gd, pup);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once each turn");
    }

    @Test
    @DisplayName("Boast can be activated by a tapped Pup after declaring it as an attacker")
    void boastAfterActualAttack() {
        Permanent pup = addCreatureReady(player1, new FearlessPup());
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(List.of(0)));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThat(pup.isTapped()).isTrue();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, pup)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, pup)).isEqualTo(1);
    }

    @Test
    @DisplayName("Boast's boost expires when the turn ends")
    void boastBoostExpiresAtEndOfTurn() {
        Permanent pup = addCreatureReady(player1, new FearlessPup());
        CombatHistoryFixtures.creatureAttacked(gd, pup);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, pup)).isEqualTo(3);

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, pup)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, pup)).isEqualTo(1);
    }

    @Test
    @DisplayName("Boast counts as used before its ability resolves")
    void cannotBoastAgainInResponse() {
        Permanent pup = addCreatureReady(player1, new FearlessPup());
        CombatHistoryFixtures.creatureAttacked(gd, pup);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once each turn");
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, pup)).isEqualTo(3);
    }
}
