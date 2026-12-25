package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * Static effect: the permanents {@code subject} names that match {@code filter} have a supertype, as
 * {@link GrantCardTypeEffect} gives a card type ("all nonland permanents are legendary", Leyline of Singularity;
 * "permanents with ice counters on them are snow", Rimefeather Owl; "enchanted permanent is legendary", In Bolas's
 * Clutches, over {@link Subjects#attached()}). {@code cards} is its reach past the battlefield, read by
 * {@code GameQueryService.cardHasSupertype}: "lands you control and land cards in your library are basic" (Rootpath
 * Purifier); {@code null} for none.
 */
public record GrantSupertypeEffect(CardSupertype supertype, PermanentSubject subject, PermanentPredicate filter,
                                   CardSubject cards) implements TypeChangingEffect {

    public GrantSupertypeEffect(CardSupertype supertype, PermanentSubject subject, PermanentPredicate filter) {
        this(supertype, subject, filter, null);
    }

    /** Every permanent {@code subject} names has {@code supertype}. */
    public GrantSupertypeEffect(CardSupertype supertype, PermanentSubject subject) {
        this(supertype, subject, null);
    }

    /** "Becomes [supertype]", of the permanent a resolution floats it on; {@link LoseSupertypeEffect} undoes it. */
    public static GrantSupertypeEffect adds(CardSupertype supertype) {
        return new GrantSupertypeEffect(Objects.requireNonNull(supertype, "supertype"), Subjects.target());
    }

    @Override
    public boolean changesItsPermanent() {
        return subject.equals(Subjects.target()) && filter == null && cards == null;
    }
}
