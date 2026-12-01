package com.github.laxika.magicalvibes.model.effect;

/**
 * Exiles the entire graveyard that contained the card targeted by a preceding effect of the same
 * spell ("…, then exile that player's graveyard" — Nurgle's Conscription).
 *
 * <p>The effect declares no target of its own: "that player's graveyard" refers back to the owner
 * of the card the preceding effect targets, so only that effect's restrictions (e.g. "target
 * creature card from an opponent's graveyard") decide which cards are legal targets. Declaring an
 * unrestricted graveyard-card target here would make target enumeration offer noncreature cards
 * the spell can't legally target.
 */
public record ExileGraveyardOfTargetCardOwnerEffect() implements CardEffect {
}
