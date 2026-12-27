package com.github.laxika.magicalvibes.model.filter;

/**
 * A predicate about what the permanent does in the combat going on: whom it attacks, what it blocks, what blocks it.
 */
public sealed interface PermanentCombatPredicate extends PermanentPredicate permits
        PermanentAttacksPlayerWithMoreLifeThanControllerPredicate,
        PermanentAttacksPlayerWithMostLifePredicate,
        PermanentAttacksWhileSourceControllerHasMostLifePredicate,
        PermanentBlockedBySourcePredicate,
        PermanentBlockingSourcePredicate,
        PermanentInCombatWithSourcePredicate,
        PermanentIsAttackingAlonePredicate,
        PermanentIsAttackingDefendingPlayerPredicate,
        PermanentIsAttackingEnchantedPlayerPredicate,
        PermanentIsAttackingMonarchPredicate,
        PermanentIsAttackingOpponentOfSourceControllerPredicate,
        PermanentIsAttackingOpponentOrTheirPlaneswalkerPredicate,
        PermanentIsAttackingOrBlockingAlonePredicate,
        PermanentIsAttackingPredicate,
        PermanentIsAttackingRememberedPlayerPredicate,
        PermanentIsAttackingSameTargetAsSourcePredicate,
        PermanentIsAttackingSourceControllerOrPlaneswalkerPredicate,
        PermanentIsAttackingSourceControllerPredicate,
        PermanentIsBlockedPredicate,
        PermanentIsBlockingPredicate,
        PermanentIsUnblockedAttackingPredicate {
}
