package com.github.laxika.magicalvibes.model.filter;

/**
 * The permanent shares a color with the card imprinted on the source while that card is still in exile (Mourner's
 * Shield). Read for "a source of your choice that ..." as the ability resolves, which fixes the colors.
 */
public record PermanentSharesColorWithImprintedCardPredicate() implements PermanentRelationPredicate {
}
