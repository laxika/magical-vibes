package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JayaBallard;
import com.github.laxika.magicalvibes.cards.i.IsamaruHoundOfKonda;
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

@CardUsed({WrathOfTheBloodmane.class, GrizzlyBears.class, JayaBallard.class, IsamaruHoundOfKonda.class})
class WrathOfTheBloodmaneTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 4 damage to target creature")
    void deals4DamageToCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new WrathOfTheBloodmane()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castInstant(player1, 0, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Wrath of the Bloodmane");
    }

    @Test
    @DisplayName("Deals 4 damage to target planeswalker")
    void deals4DamageToPlaneswalker() {
        Permanent jaya = harness.addToBattlefieldAndReturn(player2, new JayaBallard());
        jaya.setCounterCount(CounterType.LOYALTY, 5);
        harness.setHand(player1, List.of(new WrathOfTheBloodmane()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castInstant(player1, 0, jaya.getId());
        harness.passBothPriorities();

        assertThat(jaya.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a player")
    void cannotTargetPlayer() {
        harness.setHand(player1, List.of(new WrathOfTheBloodmane()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Costs {1} less while you control a legendary creature")
    void cheaperWithLegendaryCreature() {
        harness.addToBattlefield(player1, new IsamaruHoundOfKonda());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new WrathOfTheBloodmane()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A legendary noncreature permanent does not reduce the cost")
    void legendaryNoncreatureDoesNotReduce() {
        harness.addToBattlefield(player1, new JayaBallard());
        harness.setHand(player1, List.of(new WrathOfTheBloodmane()));
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("This spell cannot target players");
    }

    @Test
    @DisplayName("An opponent's legendary creature does not reduce the cost")
    void opponentsLegendaryCreatureDoesNotReduce() {
        harness.addToBattlefield(player2, new IsamaruHoundOfKonda());
        harness.setHand(player1, List.of(new WrathOfTheBloodmane()));
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("This spell cannot target players");
    }
}
