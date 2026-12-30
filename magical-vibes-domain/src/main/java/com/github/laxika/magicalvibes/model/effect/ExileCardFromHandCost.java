package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * Cost that exiles cards from the payer's hand. Unlike {@link DiscardCardTypeCost} the paid cards are exiled, so no
 * discard triggers fire.
 *
 * <p>An exact count ("Exile a card from your hand: ...") is the constructors: an activation cost paid on the
 * {@link HandCardCost} activation path, the chosen card optionally imprinted on the source, or the cards an alternative
 * cost exiles rather than the spell's mana cost being paid (Force of Will), which may be one with mana value X
 * ({@link #withManaValueX}, the Shoals). The any-number form
 * ({@link #anyNumber}) is a spell's optional additional cost, "you may exile any number of [matching] cards from your
 * hand. This spell costs {N} less to cast for each card exiled this way" (the March cycle): its cards come through the
 * cast's hand index list and each takes {@code genericReductionPerCard} off the spell's generic mana cost. Each form
 * is paid on its own path, so a consumer of a fixed count asks {@link #exactCount()} first and refuses the other: an
 * activated ability or echo can't carry the any-number form, and a spell's additional cost can't be an exact count.
 *
 * @param predicate               optional predicate cards must match (null = any card)
 * @param label                   human-readable label for the card quality, used in UI messages (may be null)
 * @param count                   with {@link Form#EXACTLY}, the number of cards exiled; with {@link Form#ANY_NUMBER}
 *                                {@link Integer#MAX_VALUE} (no maximum)
 * @param imprintOnSource         with {@link Form#EXACTLY}, whether the exiled card is remembered on the source card
 *                                for the ability's resolution
 * @param form                    how many cards are exiled
 * @param genericReductionPerCard with {@link Form#ANY_NUMBER}, the generic mana each exiled card takes off the
 *                                spell's cost
 * @param manaValueEqualsX        with one card, whether its mana value is the spell's X
 */
public record ExileCardFromHandCost(CardPredicate predicate, @RulesTextLabel String label, int count, boolean imprintOnSource,
                                    Form form, int genericReductionPerCard, boolean manaValueEqualsX) implements HandCardCost {

    /** How many matching hand cards the cost exiles. */
    public enum Form {
        /** Exactly {@code count} cards, chosen by the payer; an activation or alternative cost. */
        EXACTLY,
        /**
         * Any number of cards, zero included, each reducing the spell's generic mana cost by
         * {@code genericReductionPerCard}; a spell's optional additional cost only.
         */
        ANY_NUMBER
    }

    public ExileCardFromHandCost {
        if (form == null) {
            throw new IllegalArgumentException("A hand exile cost needs a form");
        }
        if (count < 1) {
            throw new IllegalArgumentException("exile count must be >= 1");
        }
        if (form == Form.ANY_NUMBER && (count != Integer.MAX_VALUE || imprintOnSource)) {
            throw new IllegalArgumentException("An any-number hand exile has no count and imprints nothing");
        }
        if (form != Form.ANY_NUMBER && genericReductionPerCard != 0) {
            throw new IllegalArgumentException("Only an any-number hand exile reduces the spell's cost");
        }
        if (genericReductionPerCard < 0) {
            throw new IllegalArgumentException("generic reduction must not be negative");
        }
        if (manaValueEqualsX && (form != Form.EXACTLY || count != 1)) {
            throw new IllegalArgumentException("Only one exiled card has mana value X");
        }
    }

    public ExileCardFromHandCost(CardPredicate predicate, String label, int count, boolean imprintOnSource) {
        this(predicate, label, count, imprintOnSource, Form.EXACTLY, 0, false);
    }

    public ExileCardFromHandCost() {
        this(null, null, 1, false);
    }

    public ExileCardFromHandCost(CardPredicate predicate, String label) {
        this(predicate, label, 1, false);
    }

    public ExileCardFromHandCost(CardPredicate predicate, String label, int count) {
        this(predicate, label, count, false);
    }

    /**
     * "As an additional cost to cast this spell, you may exile any number of [matching] cards from your hand. This
     * spell costs {@code genericReductionPerCard} less to cast for each card exiled this way" (the March cycle).
     */
    public static ExileCardFromHandCost anyNumber(CardPredicate predicate, int genericReductionPerCard) {
        return new ExileCardFromHandCost(predicate, null, Integer.MAX_VALUE, false, Form.ANY_NUMBER,
                genericReductionPerCard, false);
    }

    /** "Exile a [label] card with mana value X from your hand rather than pay this spell's mana cost" (the Shoals). */
    public static ExileCardFromHandCost withManaValueX(CardPredicate predicate, String label) {
        return new ExileCardFromHandCost(predicate, label, 1, false, Form.EXACTLY, 0, true);
    }

    @Override
    public boolean exactCount() {
        return form == Form.EXACTLY;
    }

    /** True for the any-number form. */
    public boolean anyNumberForm() {
        return form == Form.ANY_NUMBER;
    }

    @Override
    public boolean exilesPaidCards() {
        return true;
    }

    @Override
    public PaidWith paidWith() {
        return anyNumberForm()
                ? PaidWith.handCards(CostAction.EXILE_FROM_HAND, "Exile cards from your hand", PaidWith.OPEN)
                : PaidWith.handCards(CostAction.EXILE_FROM_HAND, "Exile " + cardPhrase() + " from your hand", count)
                .includingX(manaValueEqualsX());
    }
}
