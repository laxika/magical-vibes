package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "Put them back-to-back in the same sleeve with either card in front. They become a modal double-faced card for the rest
 * of the game. Then put that card into your hand" (Blurry Visionary): {@code front} and {@code back} each name one card
 * of a library, which leave it as one card, {@code front} being its front face. With no card for the back the front card
 * goes to the hand as it is.
 *
 * @param front the card in front
 * @param back  the other card
 */
public record PutCardsBackToBackEffect(CardSubject front, CardSubject back) implements CardEffect {

    public PutCardsBackToBackEffect {
        Objects.requireNonNull(front, "front");
        Objects.requireNonNull(back, "back");
    }
}
