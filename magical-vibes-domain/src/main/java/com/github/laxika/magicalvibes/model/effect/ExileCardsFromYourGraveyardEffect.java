package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

import java.util.Objects;

/**
 * "Exile a card from your graveyard for each 1 damage prevented this way": the controller chooses {@code count} cards of
 * their graveyard, all of them if there are fewer, and exiles them. Asks with one prompt of its own, so it can follow a
 * prevention outside of any resolution; within one, {@link ChooseCardEffect} does the same and lets later steps read
 * what was chosen.
 */
public record ExileCardsFromYourGraveyardEffect(DynamicAmount count) implements CardEffect {

    public ExileCardsFromYourGraveyardEffect {
        Objects.requireNonNull(count, "count");
    }
}
