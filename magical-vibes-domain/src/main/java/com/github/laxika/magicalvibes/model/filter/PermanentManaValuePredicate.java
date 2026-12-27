package com.github.laxika.magicalvibes.model.filter;

/** A predicate that compares the mana value of the permanent. */
public sealed interface PermanentManaValuePredicate extends PermanentPredicate permits
        PermanentHasGreatestManaValueAmongAllArtifactsPredicate,
        PermanentHasGreatestManaValueAmongAllCreaturesPredicate,
        PermanentHasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersPredicate,
        PermanentHasGreatestManaValueAmongControllerPermanentsPredicate,
        PermanentHasLowestManaValueAmongAllNonlandPermanentsPredicate,
        PermanentManaValueAtMostControlledCountPredicate,
        PermanentManaValueAtMostControlledCountersPredicate,
        PermanentManaValueAtMostControllerGraveyardCountPredicate,
        PermanentManaValueAtMostEventValuePredicate,
        PermanentManaValueAtMostOwnCountersPredicate,
        PermanentManaValueAtMostSourceControllerHandSizePredicate,
        PermanentManaValueAtMostSourceCountersPredicate,
        PermanentManaValueAtMostXPredicate,
        PermanentManaValueEqualsSourceCountersPredicate,
        PermanentManaValueEqualsTriggeringPermanentPredicate,
        PermanentManaValueEqualsTriggeringSpellPredicate,
        PermanentManaValueEqualsXPredicate,
        PermanentManaValueGreaterThanSourceCardManaValuePredicate,
        PermanentManaValueLessThanSourceManaValuePredicate,
        PermanentManaValueLessThanXPredicate,
        PermanentManaValueParityPredicate,
        PermanentMaxManaValueColorsSpentToCastPredicate,
        PermanentMaxManaValuePredicate,
        PermanentMaxManaValueXPredicate,
        PermanentMinManaValuePredicate {
}
