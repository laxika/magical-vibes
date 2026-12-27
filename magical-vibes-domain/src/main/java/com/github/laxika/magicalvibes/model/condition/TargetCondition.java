package com.github.laxika.magicalvibes.model.condition;

/** A condition about the target of the resolving spell or ability, a permanent, player, spell or card. */
public sealed interface TargetCondition extends Condition permits
        GiantWizardOrSpellDealtDamageToTargetThisTurn,
        TargetGraveyardCardManaValueAtLeast,
        TargetGraveyardCardManaValueAtMost,
        TargetGraveyardCardManaValueEqualsStepAmount,
        TargetGraveyardCardMatches,
        TargetManaValueAtMostControllerGraveyardCount,
        TargetPermanentAttackedTargetMatches,
        TargetPermanentManaValueAtMostColorsSpent,
        TargetPermanentManaValueEqualsControllerUnspentMana,
        TargetPermanentMatches,
        TargetPlayerAttackedBySubtypeControllerControlledThisTurn,
        TargetPlayerAttackedControllerDuringLastTurn,
        TargetPlayerCouldCastSorcery,
        TargetPlayerIs,
        TargetPlayerIsAfraidOfController,
        TargetPlayerIsChosenPlayer,
        TargetPlayerIsController,
        TargetPlayerMatches,
        TargetPlayerTurn,
        TargetSpellCanBeCountered,
        TargetSpellManaSpentLessThanManaValue,
        TargetSpellManaValueAtMostGreatestControlledPermanentManaValue,
        TargetSpellMatches,
        TargetSpellNoManaSpentToCast,
        TargetSpellSharesColorWithControlledCreature,
        TargetSpellWouldDestroyLandYouControl,
        TargetToughnessAtMostControllerGraveyardCount {
}
