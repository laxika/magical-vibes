package com.github.laxika.magicalvibes.model.effect;

/**
 * Transforms the source permanent to its back face if it is still on the battlefield and not
 * already transformed. No-ops otherwise, and when it has transformed since the ability was put on the
 * stack or, for a delayed triggered ability, created (CR 701.27g; Archangel Avacyn: multiple deaths
 * create multiple delayed abilities, but only the first that resolves transforms it).
 *
 * <p>As a combat-damage trigger it needs the damage-dealing permanent bound as the stack entry's
 * source, since that permanent is the one that transforms (Akki Lavarunner).
 *
 * @param flip flips the source instead (CR 710.4): it, or the flip card it's a copy of, needs {@code setFlippedHalf}
 */
public record TransformToBackFaceEffect(boolean flip) implements CardEffect {

    public TransformToBackFaceEffect() {
        this(false);
    }
}
