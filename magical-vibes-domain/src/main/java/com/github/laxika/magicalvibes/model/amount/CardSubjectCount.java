package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.effect.CardSubject;

import java.util.Objects;

/**
 * The number of cards {@code cards} names as the effect resolves: "for each land card put into a graveyard this way" is
 * the land cards an earlier step discarded or sacrificed that are in a graveyard, counted (Eumidian Wastewaker). A token
 * is no card. Read against the resolving stack entry; 0 without one.
 *
 * @param cards the cards to count
 */
public record CardSubjectCount(CardSubject cards) implements DynamicAmount {

    public CardSubjectCount {
        Objects.requireNonNull(cards, "cards");
    }
}
