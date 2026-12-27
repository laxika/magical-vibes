package com.github.laxika.magicalvibes.model.filter;

/**
 * "If that creature shares a color with the mana that land produced": the permanent is at least one of the colors of
 * the mana whose production triggered the resolving ability (the stack entry's record of the tap for mana); colorless
 * mana shares no color with anything. Nothing outside the resolution of such an ability, and none in a static ability.
 */
public record PermanentSharesColorWithProducedManaPredicate() implements PermanentRelationPredicate {
}
