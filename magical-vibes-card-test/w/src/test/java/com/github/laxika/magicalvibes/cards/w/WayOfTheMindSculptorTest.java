package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WayOfTheMindSculptor.class})
class WayOfTheMindSculptorTest extends BaseCardTest {

    @BeforeEach
    void castWay() {
        harness.setHand(player1, List.of(new WayOfTheMindSculptor()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private Permanent jace() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .findFirst().orElseThrow();
    }

    private int jaceIndex() {
        return gd.playerBattlefields.get(player1.getId()).indexOf(jace());
    }

    @Test
    @DisplayName("Entering empowers Jace 5, creating a Jace token with 5 loyalty")
    void entersEmpowersJaceFive() {
        assertThat(jace().getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
    }

    @Test
    @DisplayName("Removing three loyalty counters draws a card before the loyalty ability resolves")
    void minusThreeDrawsBeforeAbilityResolves() {
        harness.setHand(player1, List.of());
        harness.activateAbility(player1, jaceIndex(), 1, null, null);

        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Removing only one loyalty counter doesn't trigger")
    void minusOneDoesNotTrigger() {
        harness.activateAbility(player1, jaceIndex(), 0, null, null);

        assertThat(gd.stack).hasSize(1);
    }
}
