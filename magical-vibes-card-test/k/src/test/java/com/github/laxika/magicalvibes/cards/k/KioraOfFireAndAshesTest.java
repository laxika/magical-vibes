package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed(KioraOfFireAndAshes.class)
class KioraOfFireAndAshesTest extends BaseCardTest {

    @Test
    @DisplayName("Entering creates a 5/5 flying Dragon token")
    void entersCreatesDragon() {
        harness.setHand(player1, List.of(new KioraOfFireAndAshes()));
        harness.addMana(player1, ManaColor.RED, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(countPermanents(player1, "Dragon")).isZero();
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Dragon")).isEqualTo(1);
        Permanent token = findPermanent(player1, "Dragon");
        assertThat(token.getCard().isToken()).isTrue();
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, token, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Paying {8} creates another Dragon token")
    void activatedAbilityCreatesDragon() {
        harness.addToBattlefield(player1, new KioraOfFireAndAshes());
        harness.addMana(player1, ManaColor.COLORLESS, 8);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Dragon")).isEqualTo(1);
        assertThat(findPermanent(player1, "Kiora of Fire and Ashes").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Cannot activate with only seven mana")
    void cannotActivateWithoutEnoughMana() {
        harness.addToBattlefield(player1, new KioraOfFireAndAshes());
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }
}
