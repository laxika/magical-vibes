package com.github.laxika.magicalvibes.model.condition;

/**
 * A condition about the permanent, card or spell the trigger event names ("if that creature ...", "if that spell
 * ...").
 */
public sealed interface TriggeringObjectCondition extends Condition permits
        BlockPairLesserPower,
        SpellCreatureManaSpentAtLeast,
        SpellManaSpentGreaterThanSourcePower,
        SpellManaSpentGreaterThanSourceToughness,
        SpellManaValueEqualsSourceCounters,
        TriggeringCardInExile,
        TriggeringCardManaValueIsUncrossedChosenDigit,
        TriggeringCardMatches,
        TriggeringPermanentHasGreaterPowerOrToughnessThanSource,
        TriggeringPermanentHasKeyword,
        TriggeringPermanentHasSubtype,
        TriggeringPermanentHasUniqueGreatestPowerAmongAllCreatures,
        TriggeringPermanentMatches,
        TriggeringPermanentPowerGreaterThanSourcePower,
        TriggeringPermanentSharesCreatureTypeWithSource,
        TriggeringPermanentToughnessEqualsEventValue,
        TriggeringSpellMatches {
}
