package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.p.PowerWordKill;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SwarmingGoblins.class, PowerWordKill.class})
class SwarmingGoblinsTest extends BaseCardTest {

    @Test
    @DisplayName("A result from 1 through 9 creates one Goblin")
    void lowResultCreatesOneGoblin() {
        harness.forceDieRolls(9);

        castSwarmingGoblins();

        assertGoblins(1);
    }

    @Test
    @DisplayName("A result from 10 through 19 creates two Goblins")
    void middleResultCreatesTwoGoblins() {
        harness.forceDieRolls(19);

        castSwarmingGoblins();

        assertGoblins(2);
    }

    @Test
    @DisplayName("A result of 20 creates three Goblins")
    void maximumResultCreatesThreeGoblins() {
        harness.forceDieRolls(20);

        castSwarmingGoblins();

        assertGoblins(3);
    }

    private void castSwarmingGoblins() {
        harness.castFromHand(player1, new SwarmingGoblins(), "{4}{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("A result of 1 creates one Goblin")
    void minimumResultCreatesOneGoblin() {
        harness.forceDieRolls(1);

        castSwarmingGoblins();

        assertGoblins(1);
    }

    @Test
    @DisplayName("A result of 10 creates two Goblins")
    void firstMiddleResultCreatesTwoGoblins() {
        harness.forceDieRolls(10);

        castSwarmingGoblins();

        assertGoblins(2);
    }

    @Test
    @CardUsed({SwarmingGoblins.class, PowerWordKill.class})
    @DisplayName("The enter trigger creates tokens even after Swarming Goblins is destroyed")
    void triggerResolvesAfterSourceLeaves() {
        harness.forceDieRolls(20);
        harness.castFromHand(player1, new SwarmingGoblins(), "{4}{R}");
        harness.passBothPriorities();
        assertThat(findPermanents(player1, "Goblin")).isEmpty();
        Permanent source = findPermanents(player1, "Swarming Goblins").getFirst();

        harness.setHand(player2, List.of(new PowerWordKill()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, source.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Swarming Goblins");
        assertThat(findPermanents(player1, "Goblin")).isEmpty();
        resolveAllTriggers();

        assertGoblins(3);
        assertThat(findPermanents(player2, "Goblin")).isEmpty();
    }

    private void assertGoblins(int expectedCount) {
        List<Permanent> goblins = findPermanents(player1, "Goblin");
        assertThat(goblins).hasSize(expectedCount);
        assertThat(goblins).allSatisfy(goblin -> {
            assertThat(goblin.getCard().isToken()).isTrue();
            assertThat(goblin.getCard().getType()).isEqualTo(CardType.CREATURE);
            assertThat(goblin.getCard().getColor()).isEqualTo(CardColor.RED);
            assertThat(goblin.getCard().getSubtypes()).containsExactly(CardSubtype.GOBLIN);
            assertThat(gqs.getEffectivePower(gd, goblin)).isEqualTo(1);
            assertThat(gqs.getEffectiveToughness(gd, goblin)).isEqualTo(1);
        });
    }
}
