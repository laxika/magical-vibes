package com.github.laxika.magicalvibes.model.effect;

/**
 * Causes the targeted creature to lose all landwalk abilities until end of turn.
 *
 * <p>As it resolves it becomes a floating layer-6 effect on that creature (CR 613.1f), which removes the landwalk
 * keywords and the granted landwalk abilities that aren't keywords (snow landwalk) older than it (CR 613.7), while the
 * creature's own printed landwalk is gone for as long as it lasts.
 */
public record RemoveAllLandwalkAbilitiesEffect() implements CardEffect {

    @Override
    public TargetSpec targetSpec() {
        return TargetSpec.benign(TargetPredicates.creature());
    }
}
