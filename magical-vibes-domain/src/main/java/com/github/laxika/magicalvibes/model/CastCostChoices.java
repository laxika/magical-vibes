package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.UUID;

/**
 * The choices a cast from a graveyard, from exile or from the top of a library announces for its additional costs
 * (CR 601.2b), read from the same request fields a cast from hand uses. {@code payments} name the objects its costs
 * use, one entry per {@link CostId} ({@link #payment}), and each filled-in entry also announces which alternative of an
 * "[A] or [B]" additional cost is paid: {@link CostId#SACRIFICE} a sacrifice, a blight or the Food of a forage;
 * {@link CostId#TAP} the permanents a tap alternative taps; {@link CostId#GRAVEYARD_EXILE} the graveyard cards a
 * graveyard-exile alternative or a forage exiles; {@link CostId#DISCARD} a discard; {@code payLifeForAdditionalCost}
 * the life alternative. With none filled in, the mana alternative is paid. {@code kicked} announces the kicker
 * (CR 702.33a); {@code repeatedAdditionalCosts} the payments of a cost that may be paid any number of times, such as
 * multikicker (CR 702.33c), squad or a later instance of offspring (CR 702.175b), one entry per payment, as a hand cast
 * names them. A payment naming no object is dropped.
 *
 * <p>The objects the kicker's costs name are {@link CostId#KICKER}'s, and those the repeated payments name (the
 * graveyard cards squad exiles, the hand cards it discards) are {@link CostId#REPEATED_COST}'s: entries of their own,
 * so they combine with a cast whose own costs name objects through the entries above (retrace, jump-start, escape).
 *
 * <p>{@code modalXValue} is the X announced for a modal spell with {@code {X}} in its mana cost, whose mode selection
 * the cast's {@code xValue} carries instead (CR 601.2b); null announces none, which is X = 0.
 *
 * <p>{@code chosenGraveyardTargetCardIds} are the graveyard cards the caster chose, through the server's own graveyard
 * target choice, for a spell whose graveyard targets are chosen that way (CR 601.2c): a cast from exile, from the top
 * of a library or from a graveyard stops to ask for them and is made again with them announced here. Null means they
 * aren't chosen yet. A request never fills it in.
 */
public record CastCostChoices(List<CostPayment> payments, boolean payLifeForAdditionalCost, boolean kicked,
                              List<String> repeatedAdditionalCosts, Integer modalXValue,
                              List<UUID> chosenGraveyardTargetCardIds) {

    /** No objects named: an "[A] or [B]" cost pays its mana alternative, else its life one. */
    public static final CastCostChoices NONE = new CastCostChoices(List.of(), false, false, List.of(), null, null);

    public CastCostChoices {
        payments = CostPayment.dropEmpty(CostPayment.normalize(payments));
        repeatedAdditionalCosts = repeatedAdditionalCosts == null ? List.of() : List.copyOf(repeatedAdditionalCosts);
        chosenGraveyardTargetCardIds = chosenGraveyardTargetCardIds == null ? null
                : List.copyOf(chosenGraveyardTargetCardIds);
    }

    /** Only {@code payments} named, paying neither life, kicker nor a repeatable cost. */
    public static CastCostChoices naming(List<CostPayment> payments) {
        return new CastCostChoices(payments, false, false, List.of(), null, null);
    }

    /** Only the hand card discarded for a "discard a card or [B]" cost; null names none. */
    public static CastCostChoices discarding(Integer discardHandCardIndex) {
        return NONE.with(CostPayment.handCard(CostId.DISCARD, discardHandCardIndex));
    }

    /** Only the kicker announced, and the payments of a repeatable cost, naming no objects. */
    public static CastCostChoices paying(boolean kicked, List<String> repeatedAdditionalCosts) {
        return new CastCostChoices(List.of(), false, kicked, repeatedAdditionalCosts, null, null);
    }

    /** The objects these choices name to pay {@code costId}: its entry, or one naming nothing when there is none. */
    public CostPayment payment(CostId costId) {
        return CostPayment.findOrEmpty(payments, costId);
    }

    /** These choices with {@code payment} in place of any payment of the same cost; unchanged when it is null. */
    public CastCostChoices with(CostPayment payment) {
        return new CastCostChoices(CostPayment.with(payments, payment), payLifeForAdditionalCost, kicked,
                repeatedAdditionalCosts, modalXValue, chosenGraveyardTargetCardIds);
    }

    /** These choices announcing the life alternative of an "[A] or [B]" cost when {@code paid}. */
    public CastCostChoices withLifePaid(boolean paid) {
        return new CastCostChoices(payments, paid, kicked, repeatedAdditionalCosts, modalXValue,
                chosenGraveyardTargetCardIds);
    }

    /** These choices with the kicker announced, its costs naming {@code objects}' objects. */
    public CastCostChoices withKicker(CostPayment objects) {
        return new CastCostChoices(CostPayment.with(payments, objects == null ? null : objects.as(CostId.KICKER)),
                payLifeForAdditionalCost, true, repeatedAdditionalCosts, modalXValue, chosenGraveyardTargetCardIds);
    }

    /** These choices with {@code payments} of a repeatable cost, naming {@code objects}' objects to pay them. */
    public CastCostChoices withRepeatedPayments(List<String> repeatedPayments, CostPayment objects) {
        return new CastCostChoices(
                CostPayment.with(payments, objects == null ? null : objects.as(CostId.REPEATED_COST)),
                payLifeForAdditionalCost, kicked, repeatedPayments, modalXValue, chosenGraveyardTargetCardIds);
    }

    /** These choices announcing {@code x} as the modal spell's X; null announces none. */
    public CastCostChoices withModalXValue(Integer x) {
        return new CastCostChoices(payments, payLifeForAdditionalCost, kicked, repeatedAdditionalCosts, x,
                chosenGraveyardTargetCardIds);
    }

    /** These choices announcing {@code cardIds} as the graveyard cards the spell targets (CR 601.2c). */
    public CastCostChoices withChosenGraveyardTargetCardIds(List<UUID> cardIds) {
        return new CastCostChoices(payments, payLifeForAdditionalCost, kicked, repeatedAdditionalCosts, modalXValue,
                cardIds);
    }

    /**
     * The objects the kicker's costs name: {@link CostId#KICKER}'s, or, when it names none, those of
     * {@link CostId#SACRIFICE} (else {@link CostId#TAP}), {@link CostId#DISCARD} and {@link CostId#GRAVEYARD_EXILE},
     * as a cast whose own costs name no objects may name them. A cast whose own costs read those entries reads
     * {@link CostId#KICKER}'s alone.
     */
    public CostPayment kickerCostObjects() {
        CostPayment kicker = payment(CostId.KICKER);
        if (!kicker.isEmpty()) {
            return kicker;
        }
        UUID sacrificed = payment(CostId.SACRIFICE).permanentId();
        List<UUID> permanents = sacrificed != null ? List.of(sacrificed) : payment(CostId.TAP).permanentIds();
        Integer discarded = payment(CostId.DISCARD).handCardIndex();
        return CostPayment.of(CostId.KICKER, permanents, discarded == null ? List.of() : List.of(discarded),
                payment(CostId.GRAVEYARD_EXILE).graveyardCardIndices());
    }

    /**
     * Whether no object is named, the kicker isn't announced, no repeatable cost is paid and no modal X is
     * announced. Chosen graveyard targets aren't a cost and don't count.
     */
    public boolean isEmpty() {
        return payments.isEmpty() && !payLifeForAdditionalCost && !kicked && repeatedAdditionalCosts.isEmpty()
                && modalXValue == null;
    }
}
