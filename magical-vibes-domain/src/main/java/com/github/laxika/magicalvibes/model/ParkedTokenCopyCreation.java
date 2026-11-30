package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;

/**
 * A token-copy creation waiting for its creating player's answer to a "the first time you would create one or more
 * tokens" replacement (Esix, Fractal Bloom; Mirrormind Crown, Moonlit Meditation). The creation is kept as built,
 * so the answer finishes it, or creates the replacement's tokens with its instructions, without resolving the
 * creating effect again.
 *
 * @param replacement which replacement was offered, to whom, and for how many tokens
 * @param offer       the question asked, which its answer is matched against
 * @param creation    the creation as built, before its other replacements are applied
 */
public record ParkedTokenCopyCreation(PendingTokenCreationReplacement replacement, PendingMayAbility offer,
                                      TokenCreationEvent creation) {
}
