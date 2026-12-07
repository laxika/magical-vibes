package com.github.laxika.magicalvibes.model.effect;

/**
 * A modal choice made while a triggered ability resolves, after its targets were chosen.
 *
 * <p>The effect may be bound to a target group so an independently optional target remains
 * available to the modal's later options.</p>
 *
 * @param secret "secretly choose land or nonland": the other players don't learn the mode chosen
 */
public record ChooseOneAtResolutionEffect(ChooseOneEffect choice, boolean secret) implements CardEffect {

    public ChooseOneAtResolutionEffect(ChooseOneEffect choice) {
        this(choice, false);
    }

    /** "Secretly choose [one]": a choice the other players don't learn. */
    public static ChooseOneAtResolutionEffect secretly(ChooseOneEffect choice) {
        return new ChooseOneAtResolutionEffect(choice, true);
    }

    @Override
    public TargetSpec targetSpec() {
        if (choice.options().stream().flatMap(option -> option.effects().stream())
                .noneMatch(effect -> effect.targetSpec().declaredTarget() != null)) {
            return TargetSpec.NONE;
        }
        return TargetSpec.benign(TargetPredicates.permanent());
    }

    /**
     * An option's own target may be illegal and the choice still made (another option needs none); a choice whose
     * options declare no target leaves the spell's targets to the rest of it, so a spell whose every target is illegal
     * doesn't resolve (CR 608.2b): Turnabout's "that player".
     */
    @Override
    public boolean resolvesWhenTargetIllegal() {
        return targetSpec().declaredTarget() != null;
    }
}
