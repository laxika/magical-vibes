package com.github.laxika.magicalvibes.model.effect;

/** What a prevention effect does besides preventing damage, once for all the damage it prevented at once (CR 615.5). */
public enum PreventionRider {
    /** "You gain life equal to the damage prevented this way." */
    YOU_GAIN_LIFE,
    /** "For each 1 damage prevented this way, put a +1/+1 counter on that creature." */
    PLUS_ONE_COUNTER_FOR_EACH_PREVENTED,
    /**
     * "Prevent that damage and put that many +1/+1 counters on it": the counters are put even for damage that can't be
     * prevented (CR 615.12).
     */
    THAT_MANY_PLUS_ONE_COUNTERS
}
