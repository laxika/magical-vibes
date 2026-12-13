package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({LootTheNexus.class, GrizzlyBears.class, LlanowarElves.class})
class LootTheNexusTest extends BaseCardTest {

    @Test
    @DisplayName("Adds one mana of the chosen color per different power among creatures you control")
    void addsManaPerDistinctPower() {
        Permanent loot = addCreatureReady(player1, new LootTheNexus());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new LlanowarElves());

        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(gd.stack).isEmpty();
        harness.handleListChoice(player1, ManaColor.RED.name());

        // Powers 2 (Loot, Bears) and 1 (Elves) → 2 distinct
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
        assertThat(loot.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Ignores creatures opponents control")
    void ignoresOpponentsCreatures() {
        addCreatureReady(player1, new LootTheNexus());
        harness.addToBattlefield(player2, new LlanowarElves());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, ManaColor.BLUE.name());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }
}
