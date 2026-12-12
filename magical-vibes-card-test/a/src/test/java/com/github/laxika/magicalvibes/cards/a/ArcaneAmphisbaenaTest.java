package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcaneAmphisbaena.class})
class ArcaneAmphisbaenaTest extends BaseCardTest {

    @Test
    @DisplayName("Entering creates a Jace token with 2 loyalty")
    void entersEmpowersJace() {
        castAndResolveAmphisbaena();

        harness.assertOnBattlefield(player1, "Arcane Amphisbaena");
        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("A second one entering puts two more loyalty counters on the existing Jace token")
    void secondEntryEmpowersExistingJace() {
        castAndResolveAmphisbaena();
        castAndResolveAmphisbaena();

        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    private void castAndResolveAmphisbaena() {
        harness.setHand(player1, List.of(new ArcaneAmphisbaena()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
