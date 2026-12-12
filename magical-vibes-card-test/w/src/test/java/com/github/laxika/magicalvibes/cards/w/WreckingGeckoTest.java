package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.t.ThunderSalvo;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WreckingGecko.class, ThunderSalvo.class})
class WreckingGeckoTest extends BaseCardTest {

    @Test
    @DisplayName("Activated ability gives +4/+4 and trample until end of turn")
    void pumpAndTrampleUntilEndOfTurn() {
        Permanent gecko = addCreatureReady(player1, new WreckingGecko());
        harness.addMana(player1, ManaColor.GREEN, 8);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, gecko)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, gecko)).isEqualTo(9);
        assertThat(gqs.hasKeyword(gd, gecko, Keyword.TRAMPLE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, gecko)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, gecko)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, gecko, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Activated ability cannot be activated without enough mana")
    void cannotActivateWithoutEnoughMana() {
        addCreatureReady(player1, new WreckingGecko());
        harness.addMana(player1, ManaColor.GREEN, 7);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Ward counters an opponent's spell when they cannot pay")
    void wardCountersUnpaidOpponentSpell() {
        Permanent gecko = addCreatureReady(player1, new WreckingGecko());
        harness.setHand(player2, List.of(new ThunderSalvo()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castInstant(player2, 0, gecko.getId());
        resolveAllTriggers();

        assertThat(gecko.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player2, "Thunder Salvo");
    }

    @Test
    @DisplayName("Ward does not trigger for its controller's own spell")
    void wardIgnoresControllersSpell() {
        Permanent gecko = addCreatureReady(player1, new WreckingGecko());
        harness.setHand(player1, List.of(new ThunderSalvo()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, gecko.getId());
        resolveAllTriggers();

        assertThat(gecko.getMarkedDamage()).isEqualTo(2);
    }
}
