package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cost.CostContext;

import java.util.List;
import java.util.UUID;

/**
 * The rules a cast follows because of where its card is: how the card is taken from there (CR 601.2a), what lets it be
 * cast from there (CR 601.3), the alternative costs that offers (CR 601.2b), and what is paid and used up for it. One
 * for each kind of {@link CastSource}, picked by {@link CastSources}; everything else about a cast is the same from
 * everywhere.
 *
 * @param <S> the kind of source
 * @param <U> how a cast from it uses its permission
 */
interface CastSourceRules<S extends CastSource, U extends SourceCastUse> {

    /**
     * Whether a cast from {@code source} is one something lets its caster make, and not their own from a hand or of
     * their commander: its permission is checked and used up, and what it announces is asked before it pays.
     */
    default boolean needsPermission(S source) {
        return true;
    }

    /**
     * The card {@code casterId} casts from {@code source}, one the cast in progress took out included, or {@code null}.
     */
    Card card(GameData gameData, UUID casterId, S source);

    /**
     * Takes the card out of its zone as the cast begins, when it leaves it then ({@link GameData#cardBeingCast}), and
     * returns the list the cast reads it from ({@link GameData#castSourceSlot}): empty when it isn't there,
     * {@code null} for a source whose cards {@link GameData#castingSourceCards} reads where they are.
     */
    List<Card> takeOut(GameData gameData, UUID casterId, S source);

    /**
     * Checks that {@code cast} may be made from {@code source} now, and says how it uses the permission that lets it.
     * Runs the cast's own legality ({@link CastLegality#check}) in the order this source has it, before it asks
     * anything about the permission's costs.
     */
    U check(SourceCastCheck cast, S source);

    /** The costs {@code casterId} may pay rather than {@code card}'s mana cost, cast from {@code source} (CR 118.9). */
    List<HandAlternativeCost> alternativeCosts(GameData gameData, UUID casterId, S source, Card card, int xValue);

    /**
     * How the permission a cast of {@code face} from {@code source} uses lets mana be spent on it (CR 118.14), or
     * {@link AnyManaSpending#NONE}: of any type for a cast an effect makes that says so (CR 609.4b).
     */
    default AnyManaSpending manaSpending(GameData gameData, UUID casterId, S source, Card face) {
        return source.resolution() != null && source.resolution().anyManaType() ? AnyManaSpending.ANY_TYPE
                : AnyManaSpending.NONE;
    }

    /**
     * The zone the cost changes of {@code card}'s cast from {@code source} read it as cast from, or {@code null} for
     * none.
     */
    default Zone costChangeZone(S source, Card card) {
        return source.zone();
    }

    /** Whether the permission lets {@code face} be cast as though it had flash, needing no other cost for that. */
    default boolean grantsFlash(GameData gameData, UUID casterId, S source, Card face) {
        return false;
    }

    /** The generic mana less the cast costs for what {@code use} taps (harmonize, CR 702.180a). */
    default int costReduction(GameData gameData, U use) {
        return 0;
    }

    /** Pays what {@code use}'s permission costs beside its mana and {@link SourceCastUse#costs}. */
    default void payTaps(CostContext context, U use) {
    }

    /**
     * Completes the move of the card to the stack as {@code spell}, just put there with {@code card}'s characteristics:
     * uses up the permission and stamps the spell with what comes with it and with its owner.
     */
    void stamp(GameData gameData, UUID casterId, StackEntry spell, Card card, S source, U use);
}
