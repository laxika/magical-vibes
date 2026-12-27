package com.github.laxika.magicalvibes.model.filter;

/**
 * A predicate about the state the permanent is in: tapped, face down, damaged, paired, its counters, what it is
 * attached to and what is attached to it.
 */
public sealed interface PermanentStatePredicate extends PermanentPredicate permits
        PermanentAttachedToCreatureControlledBySourceControllerPredicate,
        PermanentAttachedToCreaturePredicate,
        PermanentAttachedToSourceControllerPredicate,
        PermanentAttachedToSourcePermanentPredicate,
        PermanentCanBecomeTappedPredicate,
        PermanentCanHaveCountersPredicate,
        PermanentCounterCountAtLeastPredicate,
        PermanentHasAtLeastAttachedAurasPredicate,
        PermanentHasAtLeastCountersPredicate,
        PermanentHasAttachedPermanentPredicate,
        PermanentHasCountersPredicate,
        PermanentHostedBySourcePredicate,
        PermanentIsAuraAttachedToAttackingCreatureControlledByOpponentOfSourceControllerPredicate,
        PermanentIsAuraAttachedToCreaturePredicate,
        PermanentIsAuraAttachedToLandPredicate,
        PermanentIsAuraAttachedToPermanentControlledBySourceControllerPredicate,
        PermanentIsAuraAttachedToPermanentPredicate,
        PermanentIsAuraAttachedToSourcePredicate,
        PermanentIsBestowedPredicate,
        PermanentIsDamagedPredicate,
        PermanentIsEnchantedBySourceControllerAuraPredicate,
        PermanentIsEnchantedPredicate,
        PermanentIsEquippedPredicate,
        PermanentIsFaceDownPredicate,
        PermanentIsGoadedPredicate,
        PermanentIsHauntedPredicate,
        PermanentIsHostOfSourceAuraPredicate,
        PermanentIsLastKnownHostOfSourceAuraPredicate,
        PermanentIsModifiedPredicate,
        PermanentIsPairedPredicate,
        PermanentIsRenownedPredicate,
        PermanentIsRingBearerPredicate,
        PermanentIsSuspectedPredicate,
        PermanentIsTappedPredicate,
        PermanentIsTransformedPredicate {
}
