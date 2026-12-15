package com.github.laxika.magicalvibes.model;

import java.util.List;

/**
 * The choices a cast from a graveyard, from exile or from the top of a library announces for its additional costs
 * (CR 601.2b), read from the same request fields a cast from hand uses. {@code payments} name the objects its costs
 * use, one entry per cost ({@link CostRef}, {@link #payment}), and each filled-in entry also announces which
 * alternative of an "[A] or [B]" additional cost is paid: {@link CostId#SACRIFICE} a sacrifice, a blight or the Food
 * of a forage; {@link CostId#ADDITIONAL_COST_SACRIFICE} the permanents a tap alternative taps, as a cast from hand
 * names them; {@link CostId#GRAVEYARD_EXILE} the graveyard cards a graveyard-exile alternative or a forage exiles;
 * {@link CostId#DISCARD} a discard; {@code payLifeForAdditionalCost} the life alternative. With none filled in, the
 * mana alternative is paid. {@code kicked} announces the kicker (CR 702.33a); {@code repeatedAdditionalCosts} the
 * payments of a cost that may be paid any number of times, such as multikicker (CR 702.33c), squad or a later
 * instance of offspring (CR 702.175b), one entry per payment, as a hand cast
 * names them. A payment naming no object is dropped.
 *
 * <p>The objects the kicker's costs name are {@link CostId#KICKER}'s, and those the repeated payments name (the
 * graveyard cards squad exiles, the hand cards it discards) are {@link CostId#REPEATED_COST}'s: entries of their own,
 * so they combine with the spell's own costs named through the entries above. The costs of the permission the
 * spell is cast through (retrace, jump-start, escape, flashback) are paid under {@link CostKey.Group#PERMISSION} keys
 * on the request, not here.
 *
 * <p>{@code modalXValue} is the X announced for a modal spell with {@code {X}} in its mana cost, whose mode selection
 * the cast's {@code xValue} carries instead (CR 601.2b); null announces none, which is X = 0.
 */
public record CastCostChoices(List<CostPayment> payments, boolean payLifeForAdditionalCost, boolean kicked,
                              List<String> repeatedAdditionalCosts, Integer modalXValue) {

    /** No objects named: an "[A] or [B]" cost pays its mana alternative, else its life one. */
    public static final CastCostChoices NONE = new CastCostChoices(List.of(), false, false, List.of(), null);

    public CastCostChoices {
        payments = CostPayment.dropEmpty(CostPayment.normalize(payments));
        repeatedAdditionalCosts = repeatedAdditionalCosts == null ? List.of() : List.copyOf(repeatedAdditionalCosts);
    }

    /** Only {@code payments} named, paying neither life, kicker nor a repeatable cost. */
    public static CastCostChoices naming(List<CostPayment> payments) {
        return new CastCostChoices(payments, false, false, List.of(), null);
    }

    /** Only the hand card discarded for a "discard a card or [B]" cost; null names none. */
    public static CastCostChoices discarding(Integer discardHandCardIndex) {
        return NONE.with(CostPayment.handCard(CostId.DISCARD, discardHandCardIndex));
    }

    /** Only the kicker announced, and the payments of a repeatable cost, naming no objects. */
    public static CastCostChoices paying(boolean kicked, List<String> repeatedAdditionalCosts) {
        return new CastCostChoices(List.of(), false, kicked, repeatedAdditionalCosts, null);
    }

    /** The objects these choices name to pay {@code costId}: its entry, or one naming nothing when there is none. */
    public CostPayment payment(CostRef costId) {
        return CostPayment.findOrEmpty(payments, costId);
    }

    /** These choices with {@code payment} in place of any payment of the same cost; unchanged when it is null. */
    public CastCostChoices with(CostPayment payment) {
        return new CastCostChoices(CostPayment.with(payments, payment), payLifeForAdditionalCost, kicked,
                repeatedAdditionalCosts, modalXValue);
    }

    /** These choices announcing {@code x} as the modal spell's X; null announces none. */
    public CastCostChoices withModalXValue(Integer x) {
        return new CastCostChoices(payments, payLifeForAdditionalCost, kicked, repeatedAdditionalCosts, x);
    }

    /**
     * Whether no object is named, the kicker isn't announced, no repeatable cost is paid and no modal X is
     * announced.
     */
    public boolean isEmpty() {
        return payments.isEmpty() && !payLifeForAdditionalCost && !kicked && repeatedAdditionalCosts.isEmpty()
                && modalXValue == null;
    }
}
