package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CardPileDispositionTest {

    @Test
    @DisplayName("Only the search-one-to-hand pile disposition keeps both piles face down")
    void onlySearchDispositionHasBothPilesFaceDown() {
        assertThat(CardPileDisposition.SEARCH_ONE_TO_HAND.bothPilesFaceDown()).isTrue();
        assertThat(CardPileDisposition.HAND_WITH_FACE_DOWN_PILE.bothPilesFaceDown()).isFalse();
        assertThat(CardPileDisposition.HAND.bothPilesFaceDown()).isFalse();
    }
}
