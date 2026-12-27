package com.github.laxika.magicalvibes.model.filter;

/**
 * A predicate about what the permanent did or what happened to it, this turn or before, and how it came to the
 * battlefield.
 */
public sealed interface PermanentHistoryPredicate extends PermanentPredicate permits
        PermanentActivatedThisTurnPredicate,
        PermanentAttackedDuringControllersLastTurnPredicate,
        PermanentAttackedOrBlockedThisTurnPredicate,
        PermanentAttackedSourceControllerThisTurnPredicate,
        PermanentAttackedThisTurnPredicate,
        PermanentBlockedBySourceThisTurnPredicate,
        PermanentBlockedOrWasBlockedBySubtypeThisTurnPredicate,
        PermanentBlockedOrWasBlockedThisTurnPredicate,
        PermanentBlockedThisTurnPredicate,
        PermanentCastBySourceControllerThisTurnPredicate,
        PermanentCastForWarpCostPredicate,
        PermanentCastFromZonePredicate,
        PermanentControlledContinuouslySinceBeginningOfTurnPredicate,
        PermanentCreatedBySourcePredicate,
        PermanentCrewedBySourceThisTurnPredicate,
        PermanentCrewedThisTurnBySourcePredicate,
        PermanentDealtCombatDamageToPlayerThisCombatPredicate,
        PermanentDealtCombatDamageToPlayerThisTurnPredicate,
        PermanentDealtCombatDamageToSourceControllerThisTurnPredicate,
        PermanentDealtDamageThisTurnBySourcePredicate,
        PermanentDealtDamageThisTurnPredicate,
        PermanentDealtDamageToAnythingThisTurnPredicate,
        PermanentDealtDamageToSourceControllerThisTurnPredicate,
        PermanentDealtDamageToSourceThisTurnPredicate,
        PermanentDealtExcessDamageThisTurnPredicate,
        PermanentDealtNoncombatDamageThisTurnPredicate,
        PermanentEnlistedCreatureThisCombatPredicate,
        PermanentEnteredBattlefieldThisOrLastTurnPredicate,
        PermanentEnteredBattlefieldThisTurnPredicate,
        PermanentEnteredOrCastFromZonePredicate,
        PermanentFoughtThisTurnPredicate,
        PermanentPutOntoBattlefieldBySourcePredicate,
        PermanentReceivedPlusOnePlusOneCounterThisTurnPredicate,
        PermanentReturnedWhenSourceLeftPredicate,
        PermanentTappedForSourceAbilitiesThisTurnPredicate,
        PermanentThatSaddledSourceThisTurnPredicate,
        PermanentTurnedFaceUpThisTurnPredicate,
        PermanentWasCastPredicate {
}
