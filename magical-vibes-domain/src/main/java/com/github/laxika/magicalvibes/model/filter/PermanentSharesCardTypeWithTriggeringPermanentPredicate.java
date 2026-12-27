package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches permanents that share a card type with the permanent the triggered ability's event was about: the
 * permanent {@link FilterContext#triggeringPermanentId()} names while it is on the battlefield, judged by its
 * current types (Confusion in the Ranks' "shares a card type with it" for the permanent that entered), otherwise as it
 * last existed on the battlefield (CR 608.2h; Martyr's Bond's "each opponent sacrifices a permanent that shares a card
 * type with it", Cloudstone Curio's entering permanent once it left).
 *
 * @param permanentTypesOnly whether only the permanent types count ("shares a permanent type with it", Cloudstone
 *                           Curio): artifact, battle, creature, enchantment, land and planeswalker (CR 110.4), so a
 *                           shared kindred type alone isn't enough
 */
public record PermanentSharesCardTypeWithTriggeringPermanentPredicate(boolean permanentTypesOnly)
        implements PermanentRelationPredicate {

    /** "Shares a card type with it". */
    public PermanentSharesCardTypeWithTriggeringPermanentPredicate() {
        this(false);
    }

    /** "Shares a permanent type with it" (CR 110.4). */
    public static PermanentSharesCardTypeWithTriggeringPermanentPredicate permanentType() {
        return new PermanentSharesCardTypeWithTriggeringPermanentPredicate(true);
    }
}
