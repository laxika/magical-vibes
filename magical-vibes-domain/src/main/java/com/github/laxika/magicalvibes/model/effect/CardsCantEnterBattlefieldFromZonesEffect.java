package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Set;

/**
 * Static effect: cards matching {@code filter} can't enter the battlefield from any zone listed in
 * {@code zones}. This is a continuous restriction that stops reanimation (return a matching card
 * from a graveyard to the battlefield), undying/persist returns, and effects that put matching
 * cards from libraries onto the battlefield. The blocked card stays in its current zone.
 * <p>
 * A {@code null} filter matches every card. Does not affect tokens (which are not cards).
 * <p>
 * {@code BattlefieldPlacementService} asks it for every card placed from exile, a graveyard, a library or a hand and
 * leaves a barred card in that zone, so a permanent has to be made with the zone it comes from. A site that offers a
 * choice of cards, moves others with the card or acts on what entered asks before the card leaves its zone.
 * {@link Zone#BATTLEFIELD} and {@link Zone#STACK} are not enforced.
 * <p>
 * Used by Grafdigger's Cage (DKA), which supplies a {@code CardTypePredicate(CREATURE)} filter and
 * {@code Set.of(GRAVEYARD, LIBRARY)} so only creature cards entering from a graveyard or library are
 * blocked. Floated on a player by {@link GrantStaticEffectToPlayerEffect} it is a rule change for its
 * duration that binds every card (Bad Wolf Bay's "cards can't enter from exile this turn", CR 611.2c).
 */
public record CardsCantEnterBattlefieldFromZonesEffect(CardPredicate filter, Set<Zone> zones) implements CardEffect {
}
