package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;

/**
 * "If damage would be dealt to this creature, put that many {@code counterType} counters on it instead" (Phytohydra,
 * Lichenthrope). A replacement effect, so it applies to damage that can't be prevented too; "prevent that damage and put
 * that many counters on it" is a {@link PreventDamageEffect} with a {@link PreventionRider}.
 */
public record DamagePutsCountersInsteadEffect(CounterType counterType) implements CardEffect {
}
