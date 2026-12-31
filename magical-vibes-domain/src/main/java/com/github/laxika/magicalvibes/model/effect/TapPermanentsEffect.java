package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * Taps permanent(s) as an effect (fires "becomes tapped" triggers). The {@link PermanentSubject} names which
 * permanent(s) are tapped: {@code target()} ("tap target creature"), {@code source()} ("tap this creature"),
 * {@code attached()} ("tap enchanted creature"), {@code triggering()} ("tap that creature"), or a set such as
 * {@code controlledBy(targetPlayer(), land)} ("tap all lands target player controls"), whose filter is part of the
 * subject.
 *
 * <p>Replaces the former {@code TapTargetPermanentEffect}, {@code TapSelfEffect},
 * {@code TapEnchantedCreatureEffect}, {@code TapPermanentsOfTargetPlayerEffect},
 * {@code TapAllAttackingCreaturesEffect} and {@code TapCreaturesEffect}.
 *
 * <p>"Tap up to N / any number of untapped [permanents]" is two steps: a {@link ChoosePermanentsEffect} among those that
 * can become tapped ({@code PermanentCanBecomeTappedPredicate}, CR 608.2d), then this effect over
 * {@code Subjects.thisWay(StepKind.CHOOSE)}.
 *
 * @param subject  which permanent(s) to tap
 * @param filter   the targeting restriction of a {@code target()} / {@code allTargets()} subject (null = no
 *                 restriction); a set subject carries its own filter
 * @param tappedBy the player told to tap them ("that player taps an untapped land they control"), which "whenever you
 *                 tap" abilities read; null = the effect's controller
 */
public record TapPermanentsEffect(PermanentSubject subject, PermanentPredicate filter, PlayerSubject tappedBy)
        implements CardEffect {

    public TapPermanentsEffect {
        Objects.requireNonNull(subject, "subject");
        if (filter != null && !(subject instanceof PermanentSubject.Target)
                && !(subject instanceof PermanentSubject.AllTargets)) {
            throw new IllegalArgumentException("Only a target subject takes a target filter: " + subject);
        }
        if (tappedBy != null && tappedBy.declaresTarget()) {
            throw new IllegalArgumentException("The player who taps is named without targeting them: " + tappedBy);
        }
    }

    public TapPermanentsEffect(PermanentSubject subject) {
        this(subject, null, null);
    }

    public TapPermanentsEffect(PermanentSubject subject, PermanentPredicate filter) {
        this(subject, filter, null);
    }

    /**
     * The same, tapped by {@code player} ("that player taps ..."); with several, each taps those they control ("each
     * player taps ...": {@code controllerOf} the permanents).
     */
    public TapPermanentsEffect tappedBy(PlayerSubject player) {
        return new TapPermanentsEffect(subject, filter, Objects.requireNonNull(player, "player"));
    }

    /** "Tap up to N target permanents" taps only its targets, so with none chosen it does nothing. */
    @Override
    public boolean actsOnlyOnItsTargets() {
        return subject instanceof PermanentSubject.Target;
    }

    @Override
    public TargetSpec targetSpec() {
        if (subject.declaresTarget()) {
            // The single-target validation runs requireBattlefieldTarget.
            return TargetSpec.benign(TargetPredicates.permanent(), filter);
        }
        if (subject instanceof PermanentSubject.ControlledBy controlledBy && controlledBy.players().declaresTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        if (subject instanceof PermanentSubject.Source) {
            return new TargetSpec(null, false, null, true, 1);
        }
        return TargetSpec.NONE;
    }
}
