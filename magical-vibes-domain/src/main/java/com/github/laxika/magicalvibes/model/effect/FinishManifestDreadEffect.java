package com.github.laxika.magicalvibes.model.effect;

import java.util.UUID;

/**
 * The end of {@code playerId}'s manifest dread, when "whenever you manifest dread" triggers whether or not a card was
 * there to manifest (CR 701.62b). The engine adds it behind the steps of a {@link ManifestDreadEffect}; no card has it.
 */
public record FinishManifestDreadEffect(UUID playerId) implements CardEffect {
}
