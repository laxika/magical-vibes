package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches permanents that share a creature type with the permanent the triggered ability's event was about: "creatures
 * that share a creature type with it" (Faces of the Past, Mana Echoes). Read from
 * {@link FilterContext#triggeringPermanentId()} while that permanent is on the battlefield; once it has left, from
 * {@link FilterContext#triggeringPermanentSnapshot()}, its last-known information, else from
 * {@link FilterContext#triggeringPermanentLastKnownCard()}, its card as it last existed (an enters trigger's creature
 * bounced before the ability resolved; CR 603.10a, 608.2h). The triggering permanent shares a type with itself when it
 * has one. Changeling counts as every creature type; with no triggering permanent it matches nothing.
 */
public record PermanentSharesCreatureTypeWithTriggeringPermanentPredicate() implements PermanentRelationPredicate {
}
