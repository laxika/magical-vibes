package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "Put them into their owners' graveyards": each card {@code cards} names that is in exile, looked at or revealed in a library
 * ({@code Subjects.cardsThisWay(StepKind.REVEAL)}: Dakra Mystic, "puts the rest into their graveyard") or found there by
 * a search ({@code Subjects.foundThisWay()}), or in a hand
 * ("put one of them into your graveyard" after a seek, Song of Seasons: put there, not discarded), goes to its
 * owner's graveyard, face-down ones included. The step records how many were put into a graveyard this way
 * ({@code StepKind.PUT_INTO_GRAVEYARD}).
 */
public record PutCardsIntoGraveyardEffect(CardSubject cards) implements CardEffect {

    public PutCardsIntoGraveyardEffect {
        Objects.requireNonNull(cards, "cards");
        if (cards.inHiddenZone() && !cards.lookedAt()) {
            throw new IllegalArgumentException("The step names cards in exile or chosen in a library: " + cards);
        }
    }

    @Override
    public TargetSpec targetSpec() {
        return cards.targetSpec();
    }

    @Override
    public boolean targetsAllExiledCardsInAbility() {
        return cards instanceof CardSubject.TargetExiledCard target && !target.exiledWithSource();
    }
}
