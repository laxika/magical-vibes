package com.github.laxika.magicalvibes.model;

import java.util.UUID;

/**
 * A card a player picked for a "discard N cards" choice, held out of their hand until the last pick so that every
 * picked card is discarded together. {@code applyDiscardToLibraryReplacement} is whether the player, asked as
 * they picked it, puts it on top of their library instead of into their graveyard (Library of Leng).
 */
public record StagedDiscard(UUID playerId, Card card, boolean applyDiscardToLibraryReplacement) {
}
