package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GoldmeadowStalwart.class, GoldmeadowHarrier.class})
class GoldmeadowStalwartTest extends BaseCardTest {

    @Test
    @DisplayName("Without another Kithkin in hand it costs {W} plus the additional {3}")
    void requiresExtraThreeWithoutKithkin() {
        // The Stalwart itself is a Kithkin but is on the stack, so it cannot satisfy its own reveal.
        harness.setHand(player1, List.of(new GoldmeadowStalwart()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A Kithkin in an opponent's hand does not satisfy the reveal")
    void opponentKithkinDoesNotSatisfyReveal() {
        harness.setHand(player1, List.of(new GoldmeadowStalwart()));
        harness.setHand(player2, List.of(new GoldmeadowHarrier()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The additional {3} can be paid with mana when no Kithkin is revealed")
    void payTheThreeWithMana() {
        GoldmeadowStalwart stalwart = new GoldmeadowStalwart();
        harness.setHand(player1, List.of(stalwart));
        harness.addMana(player1, ManaColor.WHITE, 4); // {W} + {3}

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Goldmeadow Stalwart");
    }

    @Test
    @DisplayName("Revealing a Kithkin card from hand lets it be cast for just {W}")
    void revealKithkinAvoidsTheThree() {
        GoldmeadowStalwart stalwart = new GoldmeadowStalwart();
        GoldmeadowHarrier kithkinInHand = new GoldmeadowHarrier();
        harness.setHand(player1, List.of(stalwart, kithkinInHand));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castWithReveal(player1, 0, 1);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Goldmeadow Stalwart");
        // Revealing does not remove the Kithkin card from hand.
        harness.assertInHand(player1, "Goldmeadow Harrier");
    }

    @Test
    @DisplayName("Avoiding the additional mana publicly reveals the Kithkin before resolution")
    void revealsKithkinAsCastingCost() {
        harness.setHand(player1, List.of(new GoldmeadowStalwart(), new GoldmeadowHarrier()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castWithReveal(player1, 0, 1);

        assertThat(gd.gameLog).anyMatch(entry -> entry.plainText().contains("reveals")
                && entry.plainText().contains("Goldmeadow Harrier"));
        harness.assertInHand(player1, "Goldmeadow Harrier");
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Goldmeadow Stalwart");
    }

    @Test
    @DisplayName("A Kithkin on the battlefield cannot replace the reveal from hand")
    void battlefieldKithkinDoesNotSatisfyReveal() {
        harness.setHand(player1, List.of(new GoldmeadowStalwart()));
        harness.addToBattlefield(player1, new GoldmeadowHarrier());
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Revealing a Kithkin does not waive the white mana cost")
    void revealDoesNotReplaceManaCost() {
        harness.setHand(player1, List.of(new GoldmeadowStalwart(), new GoldmeadowHarrier()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castWithReveal(player1, 0, 1))
                .isInstanceOf(IllegalStateException.class);
    }
}
