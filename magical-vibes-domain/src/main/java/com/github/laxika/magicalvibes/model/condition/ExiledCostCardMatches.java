package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Objects;

/**
 * "If the exiled [permanent] was …": the permanent or card exiled to pay a cost of the entry matches {@code filter}, a
 * permanent as it last existed on the battlefield (CR 608.2h). {@link SacrificedCardMatches} is the same for a sacrifice.
 *
 * @param description what it was, for the log ("a Thrull")
 */
public record ExiledCostCardMatches(CardPredicate filter, String description) implements ResolutionCondition {

    public ExiledCostCardMatches {
        Objects.requireNonNull(filter, "filter");
        Objects.requireNonNull(description, "description");
    }

    @Override
    public String conditionName() {
        return "exiled permanent was " + description;
    }

    @Override
    public String conditionNotMetReason() {
        return "the exiled permanent was not " + description;
    }
}
