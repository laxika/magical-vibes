package com.github.laxika.magicalvibes.model.effect;

import java.util.UUID;

/** The offer of a {@link FastingEffect} to {@code playerId} as their draw step would begin, made by the engine. */
public record OfferSkipDrawStepEffect(UUID playerId) implements CardEffect {
}
