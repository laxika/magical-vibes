package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * Static effect: controller may cast spells matching the given predicate as though they had flash.
 * When {@code filter} is {@code null}, grants flash to all spell types (e.g. Leyline of Anticipation).
 * Used by Shimmer Myr (CardTypePredicate(ARTIFACT)), Leyline of Anticipation (null = all types),
 * Raff Capashen, Ship's Mage (CardIsHistoricPredicate), etc.
 *
 * <p>{@code appliesToAllPlayers} widens the grant to every player rather than only the source's
 * controller — "Any player may cast creature spells … as though they had flash" (Aluren).
 *
 * <p>{@code grantsKeyword}: the cards themselves have flash (Teferi, Mage of Zhalfir), so a matching land may be played
 * at that time as well, and they are its owner's; every other grant judges the spell as its caster's (CR 112.2),
         whoever
 * owns the card. Floated on a player by a resolution ({@link GrantStaticEffectToPlayerEffect}: "you may cast creature
 * spells this turn as though they had flash", Winding Canyons),
         it is that player's; "cast spells as though they had flash" plays no land (CR 305.1, 702.8a).
 */
public record GrantFlashToCardTypeEffect(CardPredicate filter, boolean appliesToAllPlayers,
                                         boolean alternativeCostOnly, boolean grantsKeyword) implements CardEffect {

    public GrantFlashToCardTypeEffect(CardPredicate filter, boolean appliesToAllPlayers, boolean alternativeCostOnly) {
        this(filter, appliesToAllPlayers, alternativeCostOnly, false);
    }

    public GrantFlashToCardTypeEffect(CardPredicate filter, boolean appliesToAllPlayers) {
        this(filter, appliesToAllPlayers, false);
    }

    public GrantFlashToCardTypeEffect(CardPredicate filter) {
        this(filter, false);
    }
}
