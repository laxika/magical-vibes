package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

/**
 * Additional/activation/resolution cost: exile {@code count} cards from a graveyard, every one of type
 * {@code requiredType} (null = any) and matching {@code predicate} (null = no further filter), chosen by the payer. An
 * exact count ("Exile two cards from your graveyard") is the constructors; the cards come from the payer's graveyard,
 * or from one graveyard of the payer's choice with {@link #fromSingleGraveyard(int, CardType)}. A spell's cards are
 * chosen through the cast's graveyard index list.
 *
 * <p>One card from your graveyard ({@link #one}) is the count of one. It alone can carry a rider about the card it
 * exiles ({@link OneCardRider}) and imprint that card on the source ({@link #imprinting()}); an activated ability on
 * the battlefield asks for that card on its own, before the rest of the cost is paid, so the rider can price the
 * ability (Back from the Brink pays the card's mana cost) or filter by the announced X (Osgir). A spell's card comes
 * through the cast's graveyard index list like any exact count, and its rider sets the spell's X from the card.
 *
 * <p>The count forms ({@link Form}) exile a number of cards that isn't fixed by the card: an X ({@link #x}), any number
 * up to a maximum, each reducing the spell's generic mana cost ({@link #anyNumber}, {@link #upTo}), any number with
 * enough card types among them ({@link #anyNumberWithCardTypes}), or the whole graveyard ({@link #all()}). Each is paid on its own payment path, so a consumer of a fixed count asks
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
 * @param rider                  with one card from your graveyard, what the exiled card does for the rest of the cost
 *                               or the spell ({@link OneCardRider#NONE} otherwise)
 * @param minCardTypes           with {@link Form#ANY_NUMBER}, how many card types the exiled cards must have among them
 *                               (Nethergoyf's escape: four), 0 for no such condition; such a cost must be paid, where
 *                               one without it is a spell's optional additional cost
 * @param imprintOnSource        with one card from your graveyard, whether the exiled card is imprinted on the source
 *                               permanent, linking it to the ability's "the exiled card" (CR 607.2a)
 */
public record ExileCardsFromGraveyardCost(int count, CardType requiredType, CardPredicate predicate,
                                          boolean onlyFromGraveyard, boolean trackExiledCards, Form form,
                                          boolean fromSingleGraveyard, boolean requireAtLeastOne,
                                          int genericReductionPerCard, OneCardRider rider,
                                          boolean imprintOnSource, int minCardTypes)
        implements CostEffect {

    /** What the one exiled card does beyond leaving the graveyard. */
    public enum OneCardRider {
        /** Nothing. */
        NONE,
        /** The ability's mana cost is the exiled card's mana cost ("exile ... and pay its mana cost"). */
        PAY_ITS_MANA_COST,
        /** The spell's X is the exiled card's power, read as it last existed in the graveyard (Corpse Lunge). */
        X_IS_ITS_POWER,
        /** The spell's X is the exiled card's mana value (Draconic Intervention). */
        X_IS_ITS_MANA_VALUE,
        /** The exiled card's mana value must equal the ability's announced X (Osgir). */
        ITS_MANA_VALUE_IS_X
    }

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
         * {@code genericReductionPerCard}: a spell's optional additional cost; or, with {@code minCardTypes}, any
         * number of cards with that many card types among them, a part of an escape cost.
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
        if (minCardTypes < 0 || minCardTypes > 0 && form != Form.ANY_NUMBER) {
            throw new IllegalArgumentException("Only an any-number graveyard exile counts card types");
        }
        if (form == Form.ALL && (requiredType != null || predicate != null)) {
            throw new IllegalArgumentException("An all graveyard exile takes every card");
        }
        if (rider == null) {
            throw new IllegalArgumentException("A graveyard exile cost needs a rider, NONE for none");
        }
        if ((rider != OneCardRider.NONE || imprintOnSource)
                && (form != Form.EXACTLY || count != 1 || fromSingleGraveyard)) {
            throw new IllegalArgumentException("Only one card from your graveyard carries a rider or an imprint");
        }
    }

    public ExileCardsFromGraveyardCost(int count, CardType requiredType, CardPredicate predicate,
                                       boolean onlyFromGraveyard, boolean trackExiledCards, Form form,
                                       boolean fromSingleGraveyard, boolean requireAtLeastOne,
                                       int genericReductionPerCard) {
        this(count, requiredType, predicate, onlyFromGraveyard, trackExiledCards, form, fromSingleGraveyard,
                requireAtLeastOne, genericReductionPerCard, OneCardRider.NONE, false, 0);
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
        return fromSingleGraveyard(count, requiredType, null);
    }

    /**
     * "Exile {@code count} [matching] cards from a single graveyard"; with a count of one, "Exile a [matching] card from
     * a graveyard" (Thelon's Fungus card).
     */
    public static ExileCardsFromGraveyardCost fromSingleGraveyard(int count, CardType requiredType,
                                                                  CardPredicate predicate) {
        return new ExileCardsFromGraveyardCost(count, requiredType, predicate, false, false, Form.EXACTLY, true, false,
                0);
    }

    /** "Exile a [type] card from your graveyard" (null = any card). */
    public static ExileCardsFromGraveyardCost one(CardType requiredType) {
        return new ExileCardsFromGraveyardCost(1, requiredType, null);
    }

    /** "Exile a [subtype] card from your graveyard" (Scarred Vinebreeder's Elf card). */
    public static ExileCardsFromGraveyardCost one(CardSubtype requiredSubtype) {
        return new ExileCardsFromGraveyardCost(1, null, new CardSubtypePredicate(requiredSubtype));
    }

    /** "Exile a [type] or [type] card from your graveyard" (an instant or sorcery card). */
    public static ExileCardsFromGraveyardCost oneOf(CardType type, CardType otherType) {
        return new ExileCardsFromGraveyardCost(1, null, new CardAnyOfPredicate(List.of(
                new CardTypePredicate(type), new CardTypePredicate(otherType))));
    }

    /** This one card, also imprinted on the source permanent ("the exiled card"). */
    public ExileCardsFromGraveyardCost imprinting() {
        return new ExileCardsFromGraveyardCost(count, requiredType, predicate, onlyFromGraveyard, trackExiledCards,
                form, fromSingleGraveyard, requireAtLeastOne, genericReductionPerCard, rider, true, minCardTypes);
    }

    /** This one card, with {@code rider}. */
    public ExileCardsFromGraveyardCost with(OneCardRider rider) {
        return new ExileCardsFromGraveyardCost(count, requiredType, predicate, onlyFromGraveyard, trackExiledCards,
                form, fromSingleGraveyard, requireAtLeastOne, genericReductionPerCard, rider, imprintOnSource, minCardTypes);
    }

    /** "Exile X cards from your graveyard" (Harvest Pyre, Necropolis Fiend). */
    public static ExileCardsFromGraveyardCost x() {
        return x((CardType) null);
    }

    /** "Exile X [type] cards from your graveyard" (Haunting Misery's creature cards). */
    public static ExileCardsFromGraveyardCost x(CardType requiredType) {
        return new ExileCardsFromGraveyardCost(1, requiredType, null, false, false, Form.X, false, false, 0);
    }

    /** "Exile X [matching] cards from your graveyard" (Flash of Insight's blue cards). */
    public static ExileCardsFromGraveyardCost x(CardPredicate predicate) {
        return new ExileCardsFromGraveyardCost(1, null, predicate, false, false, Form.X, false, false, 0);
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

    /** "Exile any number of other cards from your graveyard with N or more card types among them" (Nethergoyf). */
    public static ExileCardsFromGraveyardCost anyNumberWithCardTypes(int minCardTypes) {
        return new ExileCardsFromGraveyardCost(Integer.MAX_VALUE, null, null, false, false, Form.ANY_NUMBER, false,
                false, 0, OneCardRider.NONE, false, minCardTypes);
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

    /** True when this exiles one card from the payer's own graveyard, the count that can carry a rider. */
    public boolean oneFromYourGraveyard() {
        return exactFromYourGraveyard() && count == 1;
    }

    /** True when this exiles two or more cards, an exact count, from the payer's own graveyard. */
    public boolean severalFromYourGraveyard() {
        return exactFromYourGraveyard() && count > 1;
    }

    /** True when the ability's mana cost is the exiled card's mana cost. */
    public boolean payExiledCardManaCost() {
        return rider == OneCardRider.PAY_ITS_MANA_COST;
    }

    /** True when the spell's X is the exiled card's power. */
    public boolean trackExiledPower() {
        return rider == OneCardRider.X_IS_ITS_POWER;
    }

    /** True when the spell's X is the exiled card's mana value. */
    public boolean trackExiledManaValue() {
        return rider == OneCardRider.X_IS_ITS_MANA_VALUE;
    }

    /** True when the exiled card's mana value must equal the ability's X. */
    public boolean manaValueEqualsX() {
        return rider == OneCardRider.ITS_MANA_VALUE_IS_X;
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

    public boolean tracksExiledCards() {
        return trackExiledCards;
    }

    @Override
    public PaidWith paidWith() {
        boolean exact = exactFromYourGraveyard();
        return PaidWith.graveyardCards("Exile " + (!exact ? "cards" : count == 1 ? "a card" : count + " cards")
                + " from your graveyard", exact ? count : PaidWith.OPEN).includingX(xForm() || manaValueEqualsX());
    }
}
