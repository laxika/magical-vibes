package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.c.ChandraSparkHunter;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({LivingLibrary.class, GrizzlyBears.class, ChandraSparkHunter.class, Forest.class})
class LivingLibraryTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing it shuffles target opponent's creature into its owner's library")
    void shufflesOpponentCreatureIntoLibrary() {
        harness.addToBattlefield(player1, new LivingLibrary());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player2, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.assertInGraveyard(player1, "Living Library");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player2.getId())).contains(bears.getCard());
    }

    @Test
    @DisplayName("Can shuffle an opponent's planeswalker into its owner's library")
    void shufflesOpponentPlaneswalkerIntoLibrary() {
        harness.addToBattlefield(player1, new LivingLibrary());
        Permanent walker = harness.addToBattlefieldAndReturn(player2, new ChandraSparkHunter());
        walker.setCounterCount(CounterType.LOYALTY, 4);
        harness.setLibrary(player2, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, walker.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Chandra, Spark Hunter");
        assertThat(gd.playerDecks.get(player2.getId())).contains(walker.getCard());
    }

    @Test
    @DisplayName("Cannot target a creature you control")
    void cannotTargetOwnCreature() {
        harness.addToBattlefield(player1, new LivingLibrary());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must");
    }

    @Test
    @DisplayName("Cannot target an opponent's land")
    void cannotTargetOpponentLand() {
        harness.addToBattlefield(player1, new LivingLibrary());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must");
    }
}
