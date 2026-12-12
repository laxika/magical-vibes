package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ProtegesAwakening.class, Forest.class})
class ProtegesAwakeningTest extends BaseCardTest {

    @Test
    @DisplayName("Creates a Jace token with six loyalty and draws a card")
    void createsJaceAndDraws() {
        harness.setLibrary(player1, List.of(new Forest()));

        castAwakening();

        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Puts six more loyalty counters on an existing Jace token instead of creating another")
    void empowersExistingJace() {
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        castAwakening();

        castAwakening();

        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(12);
    }

    private void castAwakening() {
        harness.setHand(player1, List.of(new ProtegesAwakening()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
