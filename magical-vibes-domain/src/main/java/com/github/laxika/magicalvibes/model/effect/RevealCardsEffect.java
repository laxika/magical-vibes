package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "Reveal those cards": every player is shown the cards {@code cards} names where they are (CR 701.20a), and they stay
 * there. The step records them ({@code StepKind.REVEAL}: "that card" is {@code Subjects.revealedThisWay()}). A search
 * that reveals what it finds adds it behind itself, so several searchers reveal only once all of them have chosen
 * (CR 101.4a). Cards of a hand are {@link RevealCardsFromHandEffect}.
 *
 * @param cards the cards revealed
 * @param by    who reveals them; {@code null} for each card's owner
 */
public record RevealCardsEffect(CardSubject cards, PlayerSubject by) implements CardEffect {

    public RevealCardsEffect {
        Objects.requireNonNull(cards, "cards");
    }

    /** "Each player reveals theirs." */
    public RevealCardsEffect(CardSubject cards) {
        this(cards, null);
    }
}
