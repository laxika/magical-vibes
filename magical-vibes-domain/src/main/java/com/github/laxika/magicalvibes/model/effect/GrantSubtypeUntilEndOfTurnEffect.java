package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;
import java.util.Objects;

/**
 * One-shot effect: the permanents {@code subject} names get the given subtypes for {@code duration}, each as a
 * timestamped floating layer-4 effect (CR 613.1d, 613.7) on the permanents found as it resolves.
 *
 * <p>Additive by default: "becomes a Dinosaur in addition to its other types" (CR 205.1b). With {@code overriding}
 * ({@link #becomes}) the subtypes are set instead: "target creature becomes a Frog until end of turn", "becomes a
 * Treasure artifact" replace the existing subtypes of the same kind (CR 205.1a); the first subtype replaces them and
 * the rest are added to it ("becomes a Bear Berserker"), so a type-adding effect that begins later is kept.
 *
 * <p>{@code duration} is until end of turn unless given: {@link Duration#PERMANENT} for "it becomes a Vampire in
 * addition to its other types", a "for as long as" duration that tracks the source (Kitesail Larcenist), which does
 * nothing when the source has already left as it resolves (CR 611.2b). A perpetual change is not a duration: it is
 * {@link PerpetuallyGrantCardCharacteristicsEffect}.
 *
 * @param subtypes   the subtypes granted, in order; the first is the one that overrides
 * @param subject    the permanent or set receiving them: {@link Subjects#target()}, {@link Subjects#source()}, a set,
 *                   or a target player's set
 * @param filter     narrows a set subject; {@code null} for none
 * @param duration   how long the grant applies
 * @param overriding whether the first subtype replaces the existing subtypes of its kind (CR 205.1a)
 */
public record GrantSubtypeUntilEndOfTurnEffect(List<CardSubtype> subtypes, PermanentSubject subject,
                                               PermanentPredicate filter, Duration duration, boolean overriding)
        implements CardEffect {

    public GrantSubtypeUntilEndOfTurnEffect {
        Objects.requireNonNull(subtypes, "subtypes");
        if (subtypes.isEmpty()) {
            throw new IllegalArgumentException("subtypes must not be empty");
        }
        subtypes = List.copyOf(subtypes);
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(duration, "duration");
    }

    /** "[Subject] becomes a [subtype] in addition to its other types" for {@code duration}. */
    public GrantSubtypeUntilEndOfTurnEffect(CardSubtype subtype, PermanentSubject subject,
                                           PermanentPredicate filter, Duration duration) {
        this(List.of(Objects.requireNonNull(subtype, "subtype")), subject, filter, duration, false);
    }

    /** "[Subject] becomes a [subtype] in addition to its other types until end of turn", narrowed by {@code filter}. */
    public GrantSubtypeUntilEndOfTurnEffect(CardSubtype subtype, PermanentSubject subject,
                                           PermanentPredicate filter) {
        this(subtype, subject, filter, Duration.UNTIL_END_OF_TURN);
    }

    /** "[Subject] becomes a [subtype] in addition to its other types until end of turn". */
    public GrantSubtypeUntilEndOfTurnEffect(CardSubtype subtype, PermanentSubject subject) {
        this(subtype, subject, null);
    }

    /** "[Subject] becomes a [subtype] until end of turn", replacing its subtypes of that kind (CR 205.1a). */
    public static GrantSubtypeUntilEndOfTurnEffect becomes(CardSubtype subtype, PermanentSubject subject) {
        return becomes(List.of(Objects.requireNonNull(subtype, "subtype")), subject);
    }

    /** "[Subject] becomes a [subtype] [subtype] until end of turn" ("a Bear Berserker"), replacing its creature types. */
    public static GrantSubtypeUntilEndOfTurnEffect becomes(List<CardSubtype> subtypes, PermanentSubject subject) {
        return new GrantSubtypeUntilEndOfTurnEffect(subtypes, subject, null, Duration.UNTIL_END_OF_TURN, true);
    }

    /** The same grant for {@code duration}: {@link Duration#PERMANENT}, a "for as long as" duration. */
    public GrantSubtypeUntilEndOfTurnEffect lasting(Duration duration) {
        return new GrantSubtypeUntilEndOfTurnEffect(subtypes, subject, filter, duration, overriding);
    }

    /** The first subtype: the one that overrides. */
    public CardSubtype subtype() {
        return subtypes.getFirst();
    }

    /**
     * A target player for a target player's set; nothing for another set; the source for {@link Subjects#source()};
     * else a target creature, or a target permanent when a subtype isn't a creature type ("target artifact or
     * creature ... becomes a Treasure artifact", Kitesail Larcenist).
     */
    @Override
    public TargetSpec targetSpec() {
        if (subject.declaresPlayerTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        if (subject.isSet()) {
            return TargetSpec.NONE;
        }
        if (subject instanceof PermanentSubject.Source) {
            return new TargetSpec(null, false, null, true, 1);
        }
        if (!subject.declaresTarget()) {
            return TargetSpec.NONE;
        }
        return subtypes.stream().allMatch(CardSubtype::isCreatureType)
                ? TargetSpec.benign(TargetPredicates.creature())
                : TargetSpec.benign(TargetPredicates.permanent());
    }
}
