package com.github.laxika.magicalvibes.model.filter;

/**
 * A predicate over a player. Predicates are pure data — evaluation lives in the engine's
 * targeting services, which dispatch over this sealed hierarchy.
 */
public sealed interface PlayerPredicate permits
        OpponentPreviouslyDamagedBySourcePredicate,
        PlayerDamagedBySourceCombatThisTurnPredicate,
        PlayerAttackedThisTurnPredicate,
        PlayerDamagedBySourceThisTurnPredicate,
        PlayerDealtDamageThisTurnPredicate,
        PlayerCastSpellThisTurnPredicate,
        PlayerControlsMoreCreaturesThanControllerPredicate,
        PlayerControlsMoreLandsThanControllerPredicate,
        PlayerControlsMostCreaturesPredicate,
        PlayerControlsCreaturesSharingCreatureTypePredicate,
        PlayerControlsMostLandsPredicate,
        PlayerControlsPermanentPredicate,
        PlayerAttackedBySourceThisTurnPredicate,
        PlayerHasFewerCreatureCardsInGraveyardThanControllerPredicate,
        PlayerHasMoreCardsInHandThanControllerPredicate,
        PlayerHasMoreLifeThanControllerPredicate,
        PlayerHasMostLifePredicate,
        PlayerHasGreatestSpeedPredicate,
        PlayerHasLeastLifePredicate,
        PlayerLifeExactlyPredicate,
        PlayerHasMostCardsInHandPredicate,
        PlayerSeatedInDirectionPredicate,
        PlayerLostLifeThisTurnPredicate,
        PlayerTappedLandForManaThisTurnPredicate,
        PlayerHasNoCardsInHandPredicate,
        PlayerHasCardsInZoneAtLeastPredicate,
        PlayerHasPoisonCountersAtLeastPredicate,
        PlayerRelationPredicate,
        PlayerIdPredicate,
        PlayerOtherThanTriggeringPlayerPredicate,
        PlayerChosenBySourcePredicate,
        PlayerEnchantedBySourcePredicate,
        PlayerOtherThanSourceOwnerPredicate,
        PlayerIsActiveOpponentPredicate,
        PlayerCanSearchTheirLibraryPredicate,
        PlayerCanBeMadeToDiscardPredicate,
        PlayerWithoutMaxSpeedPredicate {
}
