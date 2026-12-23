package com.github.laxika.magicalvibes.model.effect;

/**
 * "Return this spell to its owner's hand, then discard a card at random." (Hanabi Blast)
 *
 * <p>The return happens <em>before</em> the discard, so the spell card itself is one of the cards
 * that can be discarded at random — with an empty hand it always discards itself.
 */
public record ReturnThisSpellToHandThenDiscardAtRandomEffect() implements CardEffect {
}
