package com.github.laxika.magicalvibes.model.filter;

/**
 * A card "of the chosen type" after "choose a creature type" in the same resolution
 * ({@code ChooseSubtypeAtResolutionEffect}), or as the resolving spell's additional cost was paid
 * ({@code BeholdCost.optionalChosenCreatureType}), a card with changeling included (CR 702.73a) unless an effect that sets
 * creature types, applied after the characteristic-defining ability, replaced them (Conspiracy, CR 613.3); nothing while
 * none is chosen. After "each player chooses a creature type" it is "of a type chosen this way", any player's.
 */
public record CardHasTypeChosenThisResolutionPredicate() implements CardPredicate {
}
