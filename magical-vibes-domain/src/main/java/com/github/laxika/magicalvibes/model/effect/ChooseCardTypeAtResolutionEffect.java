package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;

import java.util.List;
import java.util.Objects;

/**
 * "Choose a card type" as a step: the controller chooses as the effect resolves (CR 608.2d) and the resolution keeps
 * the type, read by {@code CardHasCardTypeChosenThisResolutionPredicate} in the steps after it ("for each card of the
 * chosen type revealed this way"). "Choose creature or land" offers only {@link #allowedTypes()}.
 *
 * @param allowedTypes the card types offered
 */
public record ChooseCardTypeAtResolutionEffect(List<CardType> allowedTypes) implements CardEffect {

    public ChooseCardTypeAtResolutionEffect {
        Objects.requireNonNull(allowedTypes, "allowedTypes");
        allowedTypes = List.copyOf(allowedTypes);
        if (allowedTypes.isEmpty()) {
            throw new IllegalArgumentException("At least one card type must be offered");
        }
    }

    /** "Choose a card type": every card type is offered. */
    public ChooseCardTypeAtResolutionEffect() {
        this(List.of(CardType.values()));
    }

    /** "Choose creature or land": only {@code allowedTypes} are offered. */
    public static ChooseCardTypeAtResolutionEffect oneOf(CardType... allowedTypes) {
        return new ChooseCardTypeAtResolutionEffect(List.of(allowedTypes));
    }
}
