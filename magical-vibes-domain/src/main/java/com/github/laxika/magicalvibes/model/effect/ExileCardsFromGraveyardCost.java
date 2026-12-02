package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * Additional/activation/resolution cost: exile {@code count} cards from a graveyard, every one of type
 * {@code requiredType} (null = any) and matching {@code predicate} (null = no further filter), chosen by the payer. An
 * exact count ("Exile two cards from your graveyard") is the constructors; the cards come from the payer's graveyard,
 * or from one graveyard of the payer's choice with {@link #fromSingleGraveyard(int, CardType)}. A spell's cards are
 * chosen through the cast's graveyard index list.
 *
 * <p>The count forms ({@link Form}) exile a number of cards that isn't fixed by the card: an X ({@link #x}), any number
 * up to a maximum, each reducing the spell's generic mana cost ({@link #anyNumber}, {@link #upTo}), or the whole
 * graveyard ({@link #all()}). Each is paid on its own payment path, so a consumer of a fixed count asks
 * {@link #exactCount()} first and refuses a form it does not pay.
 *
 * @param count                  the exact number of cards exiled; with {@link Form#ANY_NUMBER} the most that may be
 *                               ({@link Integer#MAX_VALUE} for "any number"); 1 for the X and all forms
 * @param requiredType           the card type every exiled card must have (null = any)
 * @param predicate              an additional card predicate (null = no additional filter)
 * @param onlyFromGraveyard      whether this cost applies only when the spell is cast from a graveyard
 * @param trackExiledCards       whether to retain the exiled card ids on the activated ability
 * @param form                   how many cards are exiled: {@code count} of them, or one of the count forms
 * @param fromSingleGraveyard    with an exact count on an activated ability, whether the cards may come from any one
 *                               player's graveyard rather than the payer's (Night Soil)
 * @param requireAtLeastOne      with {@link Form#X}, whether X can't be 0 (Corpseweft, Ludevic)
 * @param genericReductionPerCard with {@link Form#ANY_NUMBER}, the generic mana each exiled card takes off the spell's
 *                               cost (Gorex: {2} per card)
 */
public record ExileCardsFromGraveyardCost(int count, CardType requiredType, CardPredicate predicate,
                                          boolean onlyFromGraveyard, boolean trackExiledCards, Form form,
                                          boolean fromSingleGraveyard, boolean requireAtLeastOne,
                                          int genericReductionPerCard)
        implements CostEffect {

    /** How many matching graveyard cards the cost exiles. */
    public enum Form {
        /** Exactly {@code count} cards, chosen by the payer. */
        EXACTLY,
        /**
         * X cards, X chosen and announced as the spell is cast or the ability activated (CR 107.3a, 601.2b via
         * 602.2b): a spell announces it with the cards it exiles, so its X is their number; an activated ability's
         * announced X is how many cards are exiled.
         */
        X,
        /**
         * Any number of cards up to {@code count}, zero included, each reducing the spell's generic mana cost by
         * {@code genericReductionPerCard}; a spell's optional additional cost only.
         */
        ANY_NUMBER,
        /** Every card of the payer's graveyard, with no choice; payable with an empty graveyard. */
        ALL
    }

    public ExileCardsFromGraveyardCost {
        if (form == null) {
            throw new IllegalArgumentException("A graveyard exile cost needs a form");
        }
        if (count < (form == Form.ANY_NUMBER ? 0 : 1)) {
            throw new IllegalArgumentException("A graveyard exile cost exiles at least one card: " + count);
        }
        if ((form == Form.X || form == Form.ALL) && count != 1) {
            throw new IllegalArgumentException("An X or all graveyard exile has no count");
        }
        if (form != Form.EXACTLY && (onlyFromGraveyard || trackExiledCards || fromSingleGraveyard)) {
            throw new IllegalArgumentException(
                    "Casting from a graveyard, tracking and a single graveyard are for an exact count");
        }
        if (form != Form.X && requireAtLeastOne) {
            throw new IllegalArgumentException("Only an X graveyard exile requires X to be at least one");
        }
        if (form != Form.ANY_NUMBER && genericReductionPerCard != 0) {
            throw new IllegalArgumentException("Only an any-number graveyard exile reduces the spell's cost");
        }
        if (genericReductionPerCard < 0) {
            throw new IllegalArgumentException("generic reduction must not be negative");
        }
        if (form == Form.ALL && (requiredType != null || predicate != null)) {
            throw new IllegalArgumentException("An all graveyard exile takes every card");
        }
    }

    public ExileCardsFromGraveyardCost(int count, CardType requiredType, CardPredicate predicate,
                                       boolean onlyFromGraveyard, boolean trackExiledCards) {
        this(count, requiredType, predicate, onlyFromGraveyard, trackExiledCards, Form.EXACTLY, false, false, 0);
    }

    public ExileCardsFromGraveyardCost(int count, CardType requiredType, CardPredicate predicate) {
        this(count, requiredType, predicate, false, false);
    }

    public ExileCardsFromGraveyardCost(int count, CardType requiredType, CardPredicate predicate,
                                       boolean onlyFromGraveyard) {
        this(count, requiredType, predicate, onlyFromGraveyard, false);
    }

    public ExileCardsFromGraveyardCost(int count, CardType requiredType) {
        this(count, requiredType, null);
    }

    /** "Exile {@code count} [type] cards from a single graveyard": any one player's graveyard (Night Soil). */
    public static ExileCardsFromGraveyardCost fromSingleGraveyard(int count, CardType requiredType) {
        return new ExileCardsFromGraveyardCost(count, requiredType, null, false, false, Form.EXACTLY, true, false, 0);
    }

    /** "Exile X cards from your graveyard" (Harvest Pyre, Necropolis Fiend). */
    public static ExileCardsFromGraveyardCost x() {
        return x(null);
    }

    /** "Exile X [type] cards from your graveyard" (Haunting Misery's creature cards). */
    public static ExileCardsFromGraveyardCost x(CardType requiredType) {
        return new ExileCardsFromGraveyardCost(1, requiredType, null, false, false, Form.X, false, false, 0);
    }

    /** "Exile X [type] cards from your graveyard", X at least one (Corpseweft, Ludevic). */
    public static ExileCardsFromGraveyardCost xAtLeastOne(CardType requiredType) {
        return new ExileCardsFromGraveyardCost(1, requiredType, null, false, false, Form.X, false, true, 0);
    }

    /**
     * "As an additional cost to cast this spell, you may exile any number of [matching] cards from your graveyard. This
     * spell costs {@code genericReductionPerCard} less to cast for each card exiled this way" (Gorex).
     */
    public static ExileCardsFromGraveyardCost anyNumber(CardPredicate predicate, int genericReductionPerCard) {
        return upTo(Integer.MAX_VALUE, predicate, genericReductionPerCard);
    }

    /** "You may exile up to {@code maximum} [matching] cards from your graveyard" (Redemptor Dreadnought's one). */
    public static ExileCardsFromGraveyardCost upTo(int maximum, CardPredicate predicate, int genericReductionPerCard) {
        return new ExileCardsFromGraveyardCost(maximum, null, predicate, false, false, Form.ANY_NUMBER, false, false,
                genericReductionPerCard);
    }

    /**
     * "Exile all cards from your graveyard" (Grip of Amnesia's ransom). It can be paid with an empty graveyard (Grip of
     * Amnesia's ruling), so it is always payable.
     */
    public static ExileCardsFromGraveyardCost all() {
        return new ExileCardsFromGraveyardCost(1, null, null, false, false, Form.ALL, false, false, 0);
    }

    /** True when this exiles exactly {@code count} cards rather than a count form. */
    public boolean exactCount() {
        return form == Form.EXACTLY;
    }

    /** True when this exiles exactly {@code count} cards from the payer's own graveyard. */
    public boolean exactFromYourGraveyard() {
        return form == Form.EXACTLY && !fromSingleGraveyard;
    }

    /** True for the X form. */
    public boolean xForm() {
        return form == Form.X;
    }

    /** True for the any-number (or up-to) form. */
    public boolean anyNumberForm() {
        return form == Form.ANY_NUMBER;
    }

    /** True for the whole-graveyard form. */
    public boolean allForm() {
        return form == Form.ALL;
    }

    /** The most cards the any-number form may exile. */
    public int maxCards() {
        return count;
    }

    @Override
    public int consumedGraveyardCardCount() {
        return form == Form.EXACTLY ? count : 0;
    }

    @Override
    public CardType consumedGraveyardCardType() {
        return form == Form.EXACTLY || form == Form.X ? requiredType : null;
    }

    @Override
    public boolean tracksExiledCards() {
        return trackExiledCards;
    }

}
