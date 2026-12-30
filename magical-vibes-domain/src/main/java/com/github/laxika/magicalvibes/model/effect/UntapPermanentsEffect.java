package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;
import java.util.Objects;

/**
 * Untaps permanent(s) as an effect. The {@link PermanentSubject} names which permanent(s) are untapped:
 * {@code target()} ("untap target creature"; {@code filter} restricts what can be targeted, carried on the
 * {@link #targetSpec()} predicate), {@code allTargets()} ("untap up to four target permanents" whose targets the
 * ability's target filter or slots declare), {@code source()} ("untap this creature"), {@code attached()},
 * {@code triggering()}, or a set such as {@code controlledBy(you(), creature)} ("untap all creatures you control"),
 * whose filter is part of the subject.
 *
 * <p>Replaces the former {@code UntapTargetPermanentEffect}, {@code UntapAllTargetPermanentsEffect},
 * {@code UntapSelfEffect}, {@code UntapAllControlledPermanentsEffect},
 * {@code UntapEachOtherCreatureYouControlEffect}, {@code UntapAttackedCreaturesEffect},
 * {@code UntapEquippedCreatureEffect} and {@code UntapUpToControlledPermanentsEffect}.
 *
 * <p>"Untap up to N lands" is {@link #upTo}; any other choice is a {@link ChoosePermanentsEffect} followed by this effect
 * over {@code Subjects.thisWay(StepKind.CHOOSE)}.
 *
 * @param subject which permanent(s) to untap
 * @param filter  the targeting restriction of a {@code target()} subject (null = no restriction); a set subject carries
 *                its own filter
 */
public record UntapPermanentsEffect(PermanentSubject subject, PermanentPredicate filter) implements CardEffect {

    public UntapPermanentsEffect {
        Objects.requireNonNull(subject, "subject");
        if (filter != null && !(subject instanceof PermanentSubject.Target)) {
            throw new IllegalArgumentException("Only a target subject takes a target filter: " + subject);
        }
    }

    public UntapPermanentsEffect(PermanentSubject subject) {
        this(subject, null);
    }

    /** "Untap up to [most] [what]": {@link #upTo(DynamicAmount, PlayerSubject, PermanentPredicate, String)}. */
    public static SequenceEffect upTo(int most, PlayerSubject controllers, PermanentPredicate filter, String what) {
        return upTo(new Fixed(most), controllers, filter, what);
    }

    /**
     * "Untap up to [most] [what]": as the effect resolves its controller chooses them among the tapped permanents
     * matching {@code filter} that {@code controllers} control (each player where the text names no controller), then
     * they untap together.
     *
     * @param what what is untapped, for the prompt ("up to two lands")
     */
    public static SequenceEffect upTo(DynamicAmount most, PlayerSubject controllers, PermanentPredicate filter,
                                      String what) {
        return SequenceEffect.of(
                new ChoosePermanentsEffect(Subjects.controlledBy(controllers, new PermanentAllOfPredicate(List.of(
                        filter, new PermanentIsTappedPredicate()))), new Fixed(0), most, null, what + " to untap"),
                new UntapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE)));
    }

    @Override
    public TargetSpec targetSpec() {
        return switch (subject) {
            // A single chosen permanent (filter narrows what may be targeted).
            case PermanentSubject.Target ignored -> TargetSpec.benign(TargetPredicates.permanent(), filter);
            // Garruk Wildspeaker's "untap two target lands": its targets ride entry.getTargetIds() and are validated
            // on the multi-target path, so the spec stays a no-op (PLAYER_OR_PERMANENT) to keep that path's null
            // tolerance.
            case PermanentSubject.AllTargets ignored -> TargetSpec.benign(TargetPredicates.playerOrPermanent());
            // Radiance: "untap target creature and each other creature that shares a color with it" (Rally the Righteous).
            case PermanentSubject.WithCreaturesSharingAColor sharing when sharing.declaresTarget() ->
                    TargetSpec.benign(TargetPredicates.creature());
            case PermanentSubject.ControlledBy controlledBy when controlledBy.players().declaresTarget() ->
                    TargetSpec.benign(TargetPredicates.player());
            case PermanentSubject.Source ignored -> new TargetSpec(null, false, null, true, 1);
            default -> TargetSpec.NONE;
        };
    }
}
