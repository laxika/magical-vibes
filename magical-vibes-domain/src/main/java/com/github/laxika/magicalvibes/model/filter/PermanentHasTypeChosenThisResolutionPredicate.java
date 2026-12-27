package com.github.laxika.magicalvibes.model.filter;

/**
 * "Of the chosen type" after "choose a creature type" in the same resolution
 * ({@code ChooseSubtypeAtResolutionEffect}): matches a permanent with that type, and nothing while none is
 * chosen. After "each player chooses a creature type" it is "of a type chosen this way": any of the types chosen.
 */
public record PermanentHasTypeChosenThisResolutionPredicate() implements PermanentCharacteristicPredicate {
}
