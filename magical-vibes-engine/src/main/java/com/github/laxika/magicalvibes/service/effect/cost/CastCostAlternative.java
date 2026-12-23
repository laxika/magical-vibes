package com.github.laxika.magicalvibes.service.effect.cost;

import com.github.laxika.magicalvibes.model.CostKey;

import java.util.List;
import java.util.UUID;

/**
 * One way to pay a hand card's "[A] or [B]" additional cast cost, as its caster is offered it when they announce
 * which alternative they pay (CR 601.2b). {@link AdditionalSpellCostService#castCostAlternatives} lists them.
 *
 * @param kind                 what the caster collects to pay it
 * @param label                the option's text ("Sacrifice a creature", "Pay {3}")
 * @param payable              whether the caster could pay it now (CR 118.3)
 * @param permanentIds         the permanents that can pay a sacrifice, counters or tap alternative; empty otherwise
 * @param handCardIndices      the hand indices (the spell still in hand) of the cards a discard or reveal alternative can
 *                             take; empty otherwise
 * @param graveyardCardIndices the graveyard indices of the cards a graveyard exile alternative can exile; empty
 *                             otherwise
 * @param count                how many permanents or cards the alternative takes; 0 for mana and life
 * @param manaCost             the mana a mana alternative adds to the spell's cost (CR 601.2f); null otherwise
 * @param key                  the key a payment announcing this alternative is keyed to
 *                             ({@link CostKey.Group#ADDITIONAL}, with the side): naming the objects that pay it, or
 *                             nothing for the mana and life alternatives, which take no objects (CR 601.2b)
 */
public record CastCostAlternative(Kind kind, String label, boolean payable, List<UUID> permanentIds,
                                  List<Integer> handCardIndices, List<Integer> graveyardCardIndices, int count,
                                  String manaCost, CostKey key) {

    /** What the caster collects to pay an alternative. */
    public enum Kind {
        /**
         * Nothing collected: the mana is paid with the spell's cost, announced by a payment naming nothing, and the
         * default when the request announces no side.
         */
        PAY_MANA,
        /** Nothing collected: the life is paid, announced by a payment naming nothing. */
        PAY_LIFE,
        /** One hand card. */
        DISCARD,
        /** One permanent. */
        SACRIFICE,
        /** One creature you control to put the counters on. */
        PUT_COUNTERS,
        /** {@code count} untapped permanents. */
        TAP,
        /** {@code count} graveyard cards. */
        EXILE_FROM_GRAVEYARD,
        /** One hand card, which stays in hand. */
        REVEAL
    }

    public CastCostAlternative {
        permanentIds = List.copyOf(permanentIds);
        handCardIndices = List.copyOf(handCardIndices);
        graveyardCardIndices = List.copyOf(graveyardCardIndices);
    }
}
