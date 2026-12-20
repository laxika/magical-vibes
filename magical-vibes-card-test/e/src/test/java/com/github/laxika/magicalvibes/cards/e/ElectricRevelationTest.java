package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ElectricRevelation.class, Forest.class, Mountain.class})
class ElectricRevelationTest extends BaseCardTest {

    @Test
    @DisplayName("Discard is paid while casting, before any cards are drawn")
    void discardIsPaidBeforeResolution() {
        harness.setHand(player1, List.of(new Forest(), new ElectricRevelation()));
        harness.setLibrary(player1, List.of(new Mountain(), new Forest()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstantWithDiscard(player1, 1, null, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Forest");
        harness.assertNotInGraveyard(player1, "Electric Revelation");

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        harness.assertInGraveyard(player1, "Electric Revelation");
    }

    @Test
    @DisplayName("Flashback cannot be cast with an empty hand")
    void flashbackCannotCastWithoutCardToDiscard() {
        harness.setGraveyard(player1, List.of(new ElectricRevelation()));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castFlashbackWithDiscard(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Electric Revelation");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Discards a card, then draws two cards")
    void discardsThenDrawsTwo() {
        harness.setHand(player1, List.of(new ElectricRevelation(), new Forest()));
        harness.setLibrary(player1, List.of(new Mountain(), new Forest()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstantWithDiscard(player1, 0, null, 1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(card -> card.getName())
                .containsExactlyInAnyOrder("Forest", "Mountain");
        harness.assertInGraveyard(player1, "Forest");
        harness.assertInGraveyard(player1, "Electric Revelation");
    }

    @Test
    @DisplayName("Cannot be cast without another card to discard")
    void cannotCastWithoutCardToDiscard() {
        harness.setHand(player1, List.of(new ElectricRevelation()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castInstantWithDiscard(player1, 0, null, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must discard a card to cast Electric Revelation");
    }

    @Test
    @DisplayName("Flashback also requires a discard and exiles the spell after resolving")
    void flashbackDiscardsDrawsAndExiles() {
        harness.setGraveyard(player1, List.of(new ElectricRevelation()));
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Mountain(), new Forest()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castFlashbackWithDiscard(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(card -> card.getName())
                .containsExactlyInAnyOrder("Forest", "Mountain");
        harness.assertInGraveyard(player1, "Forest");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Electric Revelation"));
    }
}
