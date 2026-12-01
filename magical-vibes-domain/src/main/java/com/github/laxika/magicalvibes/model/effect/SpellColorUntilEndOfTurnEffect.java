package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardColor;

import java.util.Set;

/**
 * A spell on the stack that becomes {@code colors} (none: colorless) until end of turn (Blind Seer): the payload of a
 * floating effect on the spell's card ({@code FloatingContinuousEffect#onCard}). When the spell resolves into a
 * permanent, the effect is made one on that permanent (CR 400.7a); otherwise it ends at the cleanup step.
 */
public record SpellColorUntilEndOfTurnEffect(Set<CardColor> colors) implements CardEffect {

    public SpellColorUntilEndOfTurnEffect {
        colors = Set.copyOf(colors);
    }
}
