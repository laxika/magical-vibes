package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.ExileAccessScope;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

/**
 * Static marker effect: "You may cast spells from among cards exiled with [this permanent]."
 * While a permanent with this effect is on the battlefield, the controller may cast cards tracked
 * for the source permanent, subject to the optional filter and restrictions below.
 *
 * @param anyManaType if true, mana of any type can be spent to cast the exiled spell
 *                    (e.g. Hostage Taker). If false, normal mana costs apply (e.g. Rona).
 * @param filter restricts which exiled cards may be cast, or {@code null} for any card
 * @param ownOnly if true, only cards owned by the source's controller may be cast
 * @param controllerTurnOnly if true, the permission applies only during the controller's turn
 * @param additionalCounterCost number of counters to remove from among creatures the controller
 *                              controls as an additional cost
 * @param manaValueLimit dynamic maximum mana value, or {@code null} for no limit
 * @param oncePerTurn whether this source can grant only one cast each turn
 * @param thisTurnOnly whether only cards exiled during the current turn qualify
 * @param withoutPayingManaCost whether qualifying spells are cast without paying their mana cost
 * @param stashCounterOnly whether this permission applies to cards with stash counters rather
 *                         than cards tracked with this source permanent
 * @param collectionCounterOnly whether this permission applies to cards with collection counters
 *                              exiled by an ability controlled by the permission's controller
 * @param persistsAfterSourceLeaves whether matching cards retain an explicit play/cast permission
 *                                  after the source permanent leaves the battlefield
 * @param grantsFlash whether matching cards may be cast as though they had flash
 * @param waterbendManaValue whether matching cards may be cast during the controller's turn by
 *                           waterbending an amount equal to the card's mana value
 * @param entryCounterType counter placed on a permanent cast with this permission, or {@code null}
 *                         when no entry counter is granted
 * @param oneShot whether this permission may be used only once total, rather than once each turn
 *                ({@code oncePerTurn})
 * @param payLifeEqualToManaValue whether the alternative cost is life equal to the spell's mana value
 * @param notOwnedOnly whether the permission excludes cards owned by the casting player
 * @param fetchCounterOnly whether this permission applies to cards marked with fetch counters
 * @param countsLandPlayForOncePerTurn whether {@code oncePerTurn} also limits playing a land
 * @param asThoughAnyColor with {@code anyManaType}, the "as though it were mana of any color" wording: a {C} symbol
 *                         is still paid only with colorless mana (CR 107.4c)
 * @param castOnly "you may cast ...": the permission casts spells and never plays a land (CR 305.1, 305.9)
 */
public record AllowCastFromCardsExiledWithSourceEffect(
        boolean anyManaType,
        CardPredicate filter,
        boolean ownOnly,
        boolean controllerTurnOnly,
        int additionalCounterCost,
        DynamicAmount manaValueLimit,
        boolean oncePerTurn,
        boolean thisTurnOnly,
        boolean withoutPayingManaCost,
        ExileAccessScope accessScope,
        boolean stashCounterOnly,
        boolean collectionCounterOnly,
        boolean persistsAfterSourceLeaves,
        boolean grantsFlash,
        boolean waterbendManaValue,
        CounterType entryCounterType,
        boolean oneShot, boolean payLifeEqualToManaValue, boolean notOwnedOnly,
        boolean fetchCounterOnly, boolean countsLandPlayForOncePerTurn, boolean asThoughAnyColor, boolean castOnly)
        implements CardEffect {

    public AllowCastFromCardsExiledWithSourceEffect(
            boolean anyManaType, CardPredicate filter, boolean ownOnly, boolean controllerTurnOnly,
            int additionalCounterCost, DynamicAmount manaValueLimit, boolean oncePerTurn,
            boolean thisTurnOnly, boolean withoutPayingManaCost, ExileAccessScope accessScope,
            boolean stashCounterOnly, boolean collectionCounterOnly,
            boolean persistsAfterSourceLeaves, boolean grantsFlash, boolean waterbendManaValue,
            CounterType entryCounterType, boolean oneShot, boolean payLifeEqualToManaValue,
            boolean notOwnedOnly, boolean fetchCounterOnly, boolean countsLandPlayForOncePerTurn,
            boolean asThoughAnyColor) {
        this(anyManaType, filter, ownOnly, controllerTurnOnly, additionalCounterCost,
                manaValueLimit, oncePerTurn, thisTurnOnly, withoutPayingManaCost, accessScope,
                stashCounterOnly, collectionCounterOnly, persistsAfterSourceLeaves, grantsFlash,
                waterbendManaValue, entryCounterType, oneShot, payLifeEqualToManaValue,
                notOwnedOnly, fetchCounterOnly, countsLandPlayForOncePerTurn, asThoughAnyColor, false);
    }

    public AllowCastFromCardsExiledWithSourceEffect(
            boolean anyManaType, CardPredicate filter, boolean ownOnly, boolean controllerTurnOnly,
            int additionalCounterCost, DynamicAmount manaValueLimit, boolean oncePerTurn,
            boolean thisTurnOnly, boolean withoutPayingManaCost, ExileAccessScope accessScope,
            boolean stashCounterOnly, boolean collectionCounterOnly,
            boolean persistsAfterSourceLeaves, boolean grantsFlash, boolean waterbendManaValue,
            CounterType entryCounterType, boolean oneShot, boolean payLifeEqualToManaValue,
            boolean notOwnedOnly, boolean fetchCounterOnly, boolean countsLandPlayForOncePerTurn) {
        this(anyManaType, filter, ownOnly, controllerTurnOnly, additionalCounterCost,
                manaValueLimit, oncePerTurn, thisTurnOnly, withoutPayingManaCost, accessScope,
                stashCounterOnly, collectionCounterOnly, persistsAfterSourceLeaves, grantsFlash,
                waterbendManaValue, entryCounterType, oneShot, payLifeEqualToManaValue,
                notOwnedOnly, fetchCounterOnly, countsLandPlayForOncePerTurn, false);
    }

    public AllowCastFromCardsExiledWithSourceEffect(
            boolean anyManaType, CardPredicate filter, boolean ownOnly, boolean controllerTurnOnly,
            int additionalCounterCost, DynamicAmount manaValueLimit, boolean oncePerTurn,
            boolean thisTurnOnly, boolean withoutPayingManaCost, ExileAccessScope accessScope,
            boolean stashCounterOnly, boolean collectionCounterOnly,
            boolean persistsAfterSourceLeaves, boolean grantsFlash, boolean waterbendManaValue,
            CounterType entryCounterType, boolean oneShot, boolean payLifeEqualToManaValue,
            boolean notOwnedOnly, boolean fetchCounterOnly) {
        this(anyManaType, filter, ownOnly, controllerTurnOnly, additionalCounterCost,
                manaValueLimit, oncePerTurn, thisTurnOnly, withoutPayingManaCost, accessScope,
                stashCounterOnly, collectionCounterOnly, persistsAfterSourceLeaves, grantsFlash,
                waterbendManaValue, entryCounterType, oneShot, payLifeEqualToManaValue,
                notOwnedOnly, fetchCounterOnly, false);
    }

    public AllowCastFromCardsExiledWithSourceEffect(boolean anyManaType) {
        this(anyManaType, null, false, false, 0, null, false, false, false,
                ExileAccessScope.CONTROLLER, false, false, false, false, false, null, false, false, false, false);
    }

    public AllowCastFromCardsExiledWithSourceEffect(boolean anyManaType, ExileAccessScope accessScope) {
        this(anyManaType, null, false, false, 0, null, false, false, false,
                accessScope, false, false, false, false, false, null, false, false, false, false);
    }

    public AllowCastFromCardsExiledWithSourceEffect(boolean anyManaType, CardPredicate filter,
                                                     boolean ownOnly, boolean controllerTurnOnly,
                                                     int additionalCounterCost) {
        this(anyManaType, filter, ownOnly, controllerTurnOnly, additionalCounterCost,
                null, false, false, false, ExileAccessScope.CONTROLLER, false, false,
                false, false, false, null, false, false, false, false);
    }

    public AllowCastFromCardsExiledWithSourceEffect(boolean anyManaType, CardPredicate filter,
                                                     boolean ownOnly, boolean controllerTurnOnly,
                                                     int additionalCounterCost, DynamicAmount manaValueLimit,
                                                     boolean oncePerTurn, boolean thisTurnOnly,
                                                     boolean withoutPayingManaCost) {
        this(anyManaType, filter, ownOnly, controllerTurnOnly, additionalCounterCost,
                manaValueLimit, oncePerTurn, thisTurnOnly, withoutPayingManaCost,
                ExileAccessScope.CONTROLLER, false, false, false, false, false, null, false, false, false, false);
    }

    public AllowCastFromCardsExiledWithSourceEffect(boolean anyManaType, CardPredicate filter,
                                                     boolean ownOnly, boolean controllerTurnOnly,
                                                     int additionalCounterCost, DynamicAmount manaValueLimit,
                                                     boolean oncePerTurn, boolean thisTurnOnly,
                                                     boolean withoutPayingManaCost,
                                                     boolean persistsAfterSourceLeaves) {
        this(anyManaType, filter, ownOnly, controllerTurnOnly, additionalCounterCost,
                manaValueLimit, oncePerTurn, thisTurnOnly, withoutPayingManaCost,
                ExileAccessScope.CONTROLLER, false, false, persistsAfterSourceLeaves, false, false, null, false, false, false, false);
    }

    public AllowCastFromCardsExiledWithSourceEffect(boolean anyManaType, CardPredicate filter,
                                                     boolean ownOnly, boolean controllerTurnOnly,
                                                     int additionalCounterCost, DynamicAmount manaValueLimit,
                                                     boolean oncePerTurn, boolean thisTurnOnly,
                                                     boolean withoutPayingManaCost,
                                                     boolean persistsAfterSourceLeaves, boolean grantsFlash) {
        this(anyManaType, filter, ownOnly, controllerTurnOnly, additionalCounterCost,
                manaValueLimit, oncePerTurn, thisTurnOnly, withoutPayingManaCost,
                ExileAccessScope.CONTROLLER, false, false, persistsAfterSourceLeaves, grantsFlash, false, null, false, false, false, false);
    }

    public static AllowCastFromCardsExiledWithSourceEffect forStashCounters(boolean anyManaType) {
        return new AllowCastFromCardsExiledWithSourceEffect(
                anyManaType, null, false, true, 0, null, false, false, false,
                ExileAccessScope.CONTROLLER, true, false, false, false, false, null, false, false, false, false);
    }

    /** Static collection-counter permission used by Evelyn, the Covetous. */
    public static AllowCastFromCardsExiledWithSourceEffect forCollectionCounters(boolean anyManaType) {
        return new AllowCastFromCardsExiledWithSourceEffect(
                anyManaType, null, false, false, 0, null, true, false, false,
                ExileAccessScope.CONTROLLER, false, true, false, false, false, null, false, false, false, false);
    }

    public static AllowCastFromCardsExiledWithSourceEffect forWaterbendManaValue(CardPredicate filter) {
        return new AllowCastFromCardsExiledWithSourceEffect(
                false, filter, false, true, 0, null, false, false, false,
                ExileAccessScope.CONTROLLER, false, false, false, false, true, null, false, false, false, false);
    }

    /** Static source-linked permission that places {@code entryCounterType} on entered permanents. */
    public static AllowCastFromCardsExiledWithSourceEffect withEntryCounter(
            CardPredicate filter, CounterType entryCounterType) {
        return new AllowCastFromCardsExiledWithSourceEffect(
                false, filter, true, false, 0, null, false, false, false,
                ExileAccessScope.CONTROLLER, false, false, false, false, false, entryCounterType, false, false, false, false);
    }

    /** Static source-linked permission that allows exactly one card to be played with any mana. */
    public static AllowCastFromCardsExiledWithSourceEffect oneCardWithAnyMana() {
        return new AllowCastFromCardsExiledWithSourceEffect(
                true, null, false, false, 0, null, false, false, false,
                ExileAccessScope.CONTROLLER, false, false, false, false, false, null, true, false, false, false);
    }
    /** Static source-linked permission that replaces a spell's mana cost with a life payment. */
    public static AllowCastFromCardsExiledWithSourceEffect payingLifeEqualToManaValue() {
        return new AllowCastFromCardsExiledWithSourceEffect(
                false, null, false, true, 0, null, false, false, false,
                ExileAccessScope.CONTROLLER, false, false, false, false, false, null, false, true, false, false);
    }

    /** Static permission for the active player to cast non-owned source-tracked spells with any mana. */
    public static AllowCastFromCardsExiledWithSourceEffect activePlayerNonOwnedWithAnyMana() {
        return new AllowCastFromCardsExiledWithSourceEffect(
                true, new CardNotPredicate(new CardTypePredicate(CardType.LAND)), false, false, 0, null, false, false, false,
                ExileAccessScope.ACTIVE_PLAYER, false, false, false, false, false, null, false, false, true, false);
    }

    /** Static permission for Haldan, Avid Arcanist to play fetch-counter cards exiled by its controller. */
    public static AllowCastFromCardsExiledWithSourceEffect forFetchCounters(
            boolean anyManaType, CardPredicate filter) {
        return new AllowCastFromCardsExiledWithSourceEffect(
                anyManaType, filter, false, false, 0, null, false, false, false,
                ExileAccessScope.CONTROLLER, false, false, false, false, false, null, false, false, false, true);
    }

    /**
     * Static permission for Share the Spoils: one land or spell each turn for the active player, spending mana as
     * though it were mana of any color.
     */
    public static AllowCastFromCardsExiledWithSourceEffect activePlayerOneCardPerTurnWithAnyMana() {
        return new AllowCastFromCardsExiledWithSourceEffect(
                true, null, false, false, 0, null, true, false, false,
                ExileAccessScope.ACTIVE_PLAYER, false, false, false, false, false, null,
                false, false, false, false, true, true);
    }

    /** "… and you may spend mana as though it were mana of any color to cast those spells" (not {C}, CR 107.4c). */
    public AllowCastFromCardsExiledWithSourceEffect withManaAsThoughAnyColor() {
        return new AllowCastFromCardsExiledWithSourceEffect(true, filter, ownOnly, controllerTurnOnly,
                additionalCounterCost, manaValueLimit, oncePerTurn, thisTurnOnly, withoutPayingManaCost, accessScope,
                stashCounterOnly, collectionCounterOnly, persistsAfterSourceLeaves, grantsFlash, waterbendManaValue,
                entryCounterType, oneShot, payLifeEqualToManaValue, notOwnedOnly, fetchCounterOnly,
                countsLandPlayForOncePerTurn, true, castOnly);
    }

    /** "You may cast ...", not "play": a land is never played with this permission (CR 305.1, 305.9). */
    public AllowCastFromCardsExiledWithSourceEffect mayOnlyCast() {
        return new AllowCastFromCardsExiledWithSourceEffect(anyManaType, filter, ownOnly, controllerTurnOnly,
                additionalCounterCost, manaValueLimit, oncePerTurn, thisTurnOnly, withoutPayingManaCost, accessScope,
                stashCounterOnly, collectionCounterOnly, persistsAfterSourceLeaves, grantsFlash, waterbendManaValue,
                entryCounterType, oneShot, payLifeEqualToManaValue, notOwnedOnly, fetchCounterOnly,
                countsLandPlayForOncePerTurn, asThoughAnyColor, true);
    }

    /** How mana may be spent to cast a spell this way. */
    public AnyManaSpending manaSpending() {
        return AnyManaSpending.of(anyManaType, asThoughAnyColor);
    }
}
