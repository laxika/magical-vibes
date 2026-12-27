package com.github.laxika.magicalvibes.model.condition;

/**
 * A condition made of others: their negation or combination, or a comparison of amounts, players or permanents it is
 * given.
 */
public sealed interface CombinedCondition extends Condition permits
        AllConditions,
        AllOf,
        AmountComparison,
        AnyOf,
        NotCondition,
        PermanentMatches,
        PlayerComparison,
        PlayerMatches,
        PlayerMeets {
}
