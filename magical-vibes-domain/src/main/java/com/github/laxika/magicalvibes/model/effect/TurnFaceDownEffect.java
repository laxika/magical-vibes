package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;
import java.util.Set;

/**
 * Turns the permanents {@code subject} names face down: "turn this creature face down" ({@link #self()}), "turn target
 * creature face down" ({@link #target(PermanentPredicate)}), "turn any number of target creatures face down" (a
 * {@code target()} subject over a multi-target group). Each becomes a 2/2 face-down permanent with no text, name,
 * subtypes or mana cost unless {@code faceDownCardTypes} / {@code faceDownSubtypes} list other characteristics
 * (CR 708.2, 708.2a; "it's a 2/2 Cyberman artifact creature").
 *
 * <p>A face-down permanent (CR 708.2b), a double-faced permanent (CR 712.13) and a meld card (CR 713.7) can't be
 * turned face down: nothing happens to it. Turning a permanent face down doesn't end a copy effect on it (CR 708.10),
 * except the copy Vesuvan Shapeshifter makes, which lasts only until it is turned face down.
 *
 * <p>Replaces the former {@code TurnSourceFaceDownEffect} and {@code TurnTargetCreatureFaceDownEffect}.
 *
 * @param subject           the permanents turned face down
 * @param filter            the targeting restriction of a {@code target()} subject (beyond being a creature), or null
 * @param faceDownCardTypes the card types the face-down permanent has
 * @param faceDownSubtypes  the subtypes the face-down permanent has
 */
public record TurnFaceDownEffect(PermanentSubject subject, PermanentPredicate filter,
                                 Set<CardType> faceDownCardTypes, Set<CardSubtype> faceDownSubtypes)
        implements CardEffect {

    public TurnFaceDownEffect {
        Objects.requireNonNull(subject, "subject");
        if (filter != null && !(subject instanceof PermanentSubject.Target)) {
            throw new IllegalArgumentException("Only a target subject takes a target filter: " + subject);
        }
        faceDownCardTypes = Set.copyOf(faceDownCardTypes);
        faceDownSubtypes = Set.copyOf(faceDownSubtypes);
    }

    /** "Turn this permanent face down." */
    public static TurnFaceDownEffect self() {
        return new TurnFaceDownEffect(Subjects.source(), null, Set.of(CardType.CREATURE), Set.of());
    }

    /** "Turn target creature [matching {@code filter}] face down." */
    public static TurnFaceDownEffect target(PermanentPredicate filter) {
        return target(filter, Set.of());
    }

    /** "Turn target creature [matching {@code filter}] face down. It's a 2/2 [subtypes] creature." */
    public static TurnFaceDownEffect target(PermanentPredicate filter, Set<CardSubtype> faceDownSubtypes) {
        return new TurnFaceDownEffect(Subjects.target(), filter, Set.of(CardType.CREATURE), faceDownSubtypes);
    }

    /** "Turn target creature face down. It's a 2/2 Cyberman artifact creature." */
    public static TurnFaceDownEffect targetAsCyberman() {
        return new TurnFaceDownEffect(Subjects.target(), null,
                Set.of(CardType.ARTIFACT, CardType.CREATURE), Set.of(CardSubtype.CYBERMAN));
    }

    @Override
    public TargetSpec targetSpec() {
        if (!subject.declaresTarget()) {
            return TargetSpec.NONE;
        }
        return filter == null
                ? TargetSpec.benign(TargetPredicates.creature())
                : TargetSpec.benign(TargetPredicates.creature(), filter);
    }
}
