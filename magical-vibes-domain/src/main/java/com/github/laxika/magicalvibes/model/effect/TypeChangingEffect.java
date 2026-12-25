package com.github.laxika.magicalvibes.model.effect;

/**
 * A continuous effect that changes a permanent's card types, subtypes or supertypes in layer 4 (CR 613.1d) and nothing
 * else. It isn't an ability: a resolution that makes a permanent "a Frog" or "legendary" floats it as it is
 * ({@link GrantStaticEffectToPermanentsEffect}), so the permanent keeps the change when it loses its abilities.
 */
public interface TypeChangingEffect extends CardEffect {

    /** Whether this changes just the permanent it floats on, rather than those a static ability's subject names. */
    boolean changesItsPermanent();
}
