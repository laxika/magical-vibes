package com.github.laxika.magicalvibes.model;

import java.util.List;

/**
 * The choices a cast from a graveyard, from exile or from the top of a library announces beside its cost payments
 * (CR 601.2b), read from the same request fields a cast from hand uses: {@code payLifeForAdditionalCost} the life
 * alternative of an "[A] or [B]" additional cost; {@code kicked} the kicker (CR 702.33a); {@code repeatedAdditionalCosts}
 * the payments of a cost that may be paid any number of times, such as multikicker (CR 702.33c), squad or a later
 * instance of offspring (CR 702.175b), one entry per payment, as a hand cast names them.
 *
 * <p>The objects every cost of the spell takes, its own additional costs' included, are paid under their
 * {@link CostKey}s on the request ({@link CastRequest#costPayments()}), as a cast from hand names them, not here.
 *
 * <p>{@code modalXValue} is the X announced for a modal spell with {@code {X}} in its mana cost, whose mode selection
 * the cast's {@code xValue} carries instead (CR 601.2b); null announces none, which is X = 0.
 */
public record CastCostChoices(boolean payLifeForAdditionalCost, boolean kicked,
                              List<String> repeatedAdditionalCosts, Integer modalXValue) {

    /** Nothing announced: an "[A] or [B]" cost named by no payment pays its mana alternative, else its life one. */
    public static final CastCostChoices NONE = new CastCostChoices(false, false, List.of(), null);

    public CastCostChoices {
        repeatedAdditionalCosts = repeatedAdditionalCosts == null ? List.of() : List.copyOf(repeatedAdditionalCosts);
    }

    /** Only the kicker announced, and the payments of a repeatable cost. */
    public static CastCostChoices paying(boolean kicked, List<String> repeatedAdditionalCosts) {
        return new CastCostChoices(false, kicked, repeatedAdditionalCosts, null);
    }

    /** These choices announcing {@code x} as the modal spell's X; null announces none. */
    public CastCostChoices withModalXValue(Integer x) {
        return new CastCostChoices(payLifeForAdditionalCost, kicked, repeatedAdditionalCosts, x);
    }

    /** Whether nothing is announced: neither the life alternative nor the kicker, no repeated payment, no modal X. */
    public boolean isEmpty() {
        return !payLifeForAdditionalCost && !kicked && repeatedAdditionalCosts.isEmpty() && modalXValue == null;
    }
}
