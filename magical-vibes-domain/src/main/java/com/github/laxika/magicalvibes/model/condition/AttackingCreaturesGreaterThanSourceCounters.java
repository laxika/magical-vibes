package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.CounterType;

/** True when the number of attacking creatures its controller controls exceeds the source's counter count. */
public record AttackingCreaturesGreaterThanSourceCounters(CounterType counterType) implements CombatCondition {

    @Override
    public String conditionName() {
        return "more attacking creatures than " + counterType.name().toLowerCase() + " counters on this permanent";
    }

    @Override
    public String conditionNotMetReason() {
        return "the number of attacking creatures was not greater than the source's counters";
    }
}
