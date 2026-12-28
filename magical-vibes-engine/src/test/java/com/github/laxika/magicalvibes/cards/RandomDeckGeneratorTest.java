package com.github.laxika.magicalvibes.cards;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class RandomDeckGeneratorTest {

    private final RandomDeckGenerator generator = GameTestHarness.randomDeckGenerator();

    @Test
    @DisplayName("Every spell of a deck drawn from all sets has only colors of the deck")
    void spellsMatchTheDeckColors() {
        Random rng = new Random(1);
        for (int i = 0; i < 20; i++) {
            RandomDeckGenerator.GeneratedDeck deck = generator.generate(rng, null);

            assertThat(deck.cards()).hasSize(RandomDeckGenerator.DECK_SIZE);
            assertThat(deck.cards()).filteredOn(card -> !card.hasType(CardType.LAND))
                    .hasSize(RandomDeckGenerator.SPELL_COUNT)
                    .allSatisfy(card -> assertThat(deck.colors()).containsAll(card.getColors()));
        }
    }

    @Test
    @DisplayName("Two decks never share a card object, even when they hold the same printing")
    void decksHaveTheirOwnCards() {
        Map<Card, Boolean> seen = new IdentityHashMap<>();
        for (int i = 0; i < 2; i++) {
            for (Card card : generator.generate(new Random(7), null).cards()) {
                assertThat(seen.put(card, true)).isNull();
            }
        }
    }
}
