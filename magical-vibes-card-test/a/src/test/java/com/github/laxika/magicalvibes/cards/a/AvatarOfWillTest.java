package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.SphereOfResistance;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvatarOfWill.class, SphereOfResistance.class})
class AvatarOfWillTest extends BaseCardTest {

    @Test
    @DisplayName("Cannot cast Avatar of Will for {U}{U} when every opponent has cards in hand")
    void cannotCastWithCardsInOpponentsHands() {
        harness.setHand(player1, List.of(new AvatarOfWill()));
        harness.setHand(player2, List.of(new AvatarOfWill()));

        assertThatThrownBy(() -> harness.castFromHand(player1, new AvatarOfWill(), "{U}{U}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Can cast Avatar of Will for {U}{U} when an opponent has no cards in hand")
    void canCastWithEmptyOpponentHand() {
        harness.setHand(player2, List.of());
        harness.castFromHand(player1, new AvatarOfWill(), "{U}{U}");

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Can pay the full cost when the opponent has cards in hand")
    void canCastForFullCost() {
        harness.setHand(player2, List.of(new AvatarOfWill()));
        harness.castFromHand(player1, new AvatarOfWill(), "{6}{U}{U}");

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Avatar of Will");
    }

    @Test
    @DisplayName("The reduction does not remove either blue mana requirement")
    void cannotReplaceBlueManaWithGenericMana() {
        harness.setHand(player2, List.of());

        assertThatThrownBy(() -> harness.castFromHand(player1, new AvatarOfWill(), "{1}{U}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The opponent gaining a card after casting does not affect resolution")
    void reductionConditionIsOnlyCheckedWhenCasting() {
        harness.setHand(player2, List.of());
        harness.castFromHand(player1, new AvatarOfWill(), "{U}{U}");
        harness.setHand(player2, List.of(new AvatarOfWill()));

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Avatar of Will");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The reduction looks at the hand of the casting player's opponent when the second player casts it")
    void reductionAppliesForSecondPlayer() {
        harness.forceActivePlayer(player2);
        harness.setHand(player1, List.of());
        harness.castFromHand(player2, new AvatarOfWill(), "{U}{U}");

        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Avatar of Will");
    }

    @Test
    @CardUsed({AvatarOfWill.class, SphereOfResistance.class})
    @DisplayName("A cost increase is added to the reduced cost")
    void costIncreaseAppliesWithReduction() {
        harness.addToBattlefield(player2, new SphereOfResistance());
        harness.setHand(player2, List.of());

        assertThatThrownBy(() -> harness.castFromHand(player1, new AvatarOfWill(), "{U}{U}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        // The failed attempt leaves {U}{U} in the pool, so only the added {1} is still missing.
        harness.castFromHand(player1, new AvatarOfWill(), "{1}");

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).hasSize(1);
    }
}
