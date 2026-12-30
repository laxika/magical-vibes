package com.github.laxika.magicalvibes.model.condition;

/** A condition about what an earlier step of the same resolution, or a cost of the spell or ability, did. */
public sealed interface ResolutionCondition extends Condition permits
        CardsStillInZone,
        HappenedThisWay,
        SacrificedCardMatches,
        ExiledCostCardMatches,
        VoteResult,
        WonClash {
}
