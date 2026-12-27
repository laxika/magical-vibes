package com.github.laxika.magicalvibes.model.condition;

/** A condition about the attack being declared or the combat going on: who attacks, whom, with how many. */
public sealed interface CombatCondition extends Condition permits
        AllMatchingCreaturesAttack,
        AttackedOpponentHasMoreLifeThanAnotherOpponent,
        AttackedPlayerPoisoned,
        AttackedTargetIsMonarch,
        AttackedTargetIsOpponent,
        AttackedTargetMatches,
        AttackersHavePowerOrToughnessEqualToSourceChosenNumber,
        AttackingCreaturesGreaterThanSourceCounters,
        AttackingPlayerIsOpponent,
        AttacksAlone,
        AttacksEnchantedPlayer,
        AttacksPlayerAlone,
        ControllerAndEnchantedPlayerAttackEachOther,
        CreatureAttackingAndCreatureBlocking,
        CreatureAttackingController,
        MinimumAttackersThisCombat,
        OpponentAttacksPlaneswalker,
        OpponentAttacksWithAtLeastCreatures,
        OpponentsAttackWithAtLeastCreatures,
        PlayerAttacksNotController,
        PlayerAttacksOneOrMoreOfYourOpponents {
}
