package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.replacement.DrawEvent;

/**
 * The drawing player's offer of an optional {@link DrawReplacementEffect} for one draw, made by the engine: accepted,
 * the replacement's effects happen instead of {@code draw}; declined, the draw goes on through the other replacements.
 *
 * @param key identifies the offered replacement among those of {@code draw}
 */
public record OfferedDrawReplacementEffect(DrawReplacementEffect replacement, DrawEvent draw, String key)
        implements CardEffect {

    /** The draws after this one wait for the answer (CR 121.6b). */
    @Override
    public boolean pausesDrawInstruction() {
        return true;
    }
}
