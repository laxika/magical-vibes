package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * The "target X" of an instruction whose verb acts on something the target only leads to: "return all creatures
 * blocking or blocked by target creature", "attach all Auras enchanting target permanent to another permanent". This
 * step only declares the target ({@link #targetSpec()}); it does nothing as it resolves. The steps beside it read the
 * target through a subject relative to it ({@code blockersOf(target(), ...)}, {@code blockedBy(target(), ...)},
 * {@code attachmentsOf(target(), ...)}, {@code attachedTo(target(), ...)}, {@code controllerOf(target())}), which
 * declare none themselves.
 *
 * <p>The target is chosen like any other as the spell is cast or the ability is put on the stack (CR 601.2c, 603.3d),
 * under the card's or the mode's target filter as well, and is checked again as it resolves: when it is illegal by then
 * the spell or ability doesn't resolve (CR 608.2b). Use it only when no step of the ability acts on the target itself;
 * such a step ("destroy target Equipment", then "that creature") declares it already.
 *
 * @param target what is legal to target, and whether the ability harms it ({@link TargetSpec#harmful()}, the AI's
 *               prior on whose permanent to aim at; a benign declaration aims at no board in particular)
 */
public record DeclareTargetEffect(TargetSpec target) implements CardEffect {

    public DeclareTargetEffect {
        Objects.requireNonNull(target, "target");
        if (target.declaredTarget() == null) {
            throw new IllegalArgumentException("A target declaration declares a target: " + target);
        }
    }

    /** "Target [kind]" the ability doesn't harm, or whose harm depends on the board ("target creature" of Trial). */
    public static DeclareTargetEffect of(TargetPredicate target) {
        return new DeclareTargetEffect(TargetSpec.benign(target));
    }

    @Override
    public TargetSpec targetSpec() {
        return target;
    }
}
