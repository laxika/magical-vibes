package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.Zone;

/**
 * Permanents whose spell was cast from the given zone, as recorded on the permanent when it entered
 * from the stack, a hand being its caster's own ("if you cast it from your hand"): one cast from another player's hand
 * (Sen Triplets) doesn't match {@code HAND}. A permanent that entered without being cast never matches.
 */
public record PermanentCastFromZonePredicate(Zone zone) implements PermanentHistoryPredicate {
}
