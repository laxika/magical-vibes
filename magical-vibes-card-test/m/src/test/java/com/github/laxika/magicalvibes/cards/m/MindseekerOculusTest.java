package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MindseekerOculus.class})
class MindseekerOculusTest extends BaseCardTest {

    @Test
    @DisplayName("Entering creates a Jace token with four loyalty when you control none")
    void createsJaceWithFourLoyalty() {
        castOculus();

        assertThat(jaceTokens()).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(4));
    }

    @Test
    @DisplayName("Entering again puts four loyalty on the existing Jace token instead of creating another")
    void empowersExistingJace() {
        castOculus();
        castOculus();

        assertThat(jaceTokens()).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(8));
    }

    private void castOculus() {
        harness.setHand(player1, List.of(new MindseekerOculus()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
