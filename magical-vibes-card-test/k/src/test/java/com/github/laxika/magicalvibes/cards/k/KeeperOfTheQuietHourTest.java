package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KeeperOfTheQuietHour.class})
class KeeperOfTheQuietHourTest extends BaseCardTest {

    @Test
    @DisplayName("Entering creates a Jace token with 2 loyalty")
    void entersEmpowersJace() {
        castAndResolveKeeper();

        harness.assertOnBattlefield(player1, "Keeper of the Quiet Hour");
        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("A second one entering puts two more loyalty counters on the existing Jace token")
    void secondEntryEmpowersExistingJace() {
        castAndResolveKeeper();
        castAndResolveKeeper();

        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    private void castAndResolveKeeper() {
        harness.setHand(player1, List.of(new KeeperOfTheQuietHour()));
        harness.addMana(player1, ManaColor.BLUE, 3);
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
