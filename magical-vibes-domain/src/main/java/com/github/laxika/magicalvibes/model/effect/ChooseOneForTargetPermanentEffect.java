package com.github.laxika.magicalvibes.model.effect;

import java.util.List;

/**
 * A "choose one" whose every mode acts on the same target the spell or ability already declared ("target creature
 * loses your choice of flying, first strike, or trample", "becomes your choice of a 1/1 Frog or a 4/4 Octopus").
 *
 * <p>{@link ChooseOneEffect} declares no target of its own; this one declares {@link #target()} (any permanent, or a
 * creature for {@link #creature(List)}), so the target is chosen as the spell is cast or the ability is put on the
 * stack and rides on the stack entry. The mode is picked as it resolves through the shared
 * {@code ChoiceContext.ChooseModeChoice} flow, and the chosen mode's effects read that same target; choosing the mode
 * then never asks for a new target. Because every mode acts on the same object, picking the mode at resolution rather
 * than on casting cannot change which targets are legal.</p>
 *
 * <p>With no target left on the entry ("up to one" with none chosen), the mode is still asked when some mode also acts
 * on something other than the target (Ballroom Brawlers' "this creature and up to one other target creature"),
 * otherwise nothing happens. The AI reads the target's polarity from all the modes' effects together.</p>
 *
 * @param options the modes, in card-text order
 * @param target  what the shared target may be
 */
public record ChooseOneForTargetPermanentEffect(List<ChooseOneEffect.ChooseOneOption> options, TargetPredicate target)
        implements CardEffect {

    /** Every mode acts on the same target permanent. */
    public ChooseOneForTargetPermanentEffect(List<ChooseOneEffect.ChooseOneOption> options) {
        this(options, TargetPredicates.permanent());
    }

    /** Every mode acts on the same target creature. */
    public static ChooseOneForTargetPermanentEffect creature(List<ChooseOneEffect.ChooseOneOption> options) {
        return new ChooseOneForTargetPermanentEffect(options, TargetPredicates.creature());
    }

    /** Whether a mode also acts on something other than the shared target, so the mode matters with no target. */
    public boolean actsBeyondTheTarget() {
        return options.stream()
                .flatMap(option -> option.effects().stream())
                .anyMatch(effect -> effect.targetSpec().declaredTarget() == null);
    }

    @Override
    public TargetSpec targetSpec() {
        return TargetSpec.benign(target);
    }
}
