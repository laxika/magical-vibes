package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;

import java.util.List;
import java.util.Objects;

/**
 * One-shot effect: the targeted creature (or the permanent or set {@code subject} names:
 * {@link Subjects#source()} for "this creature becomes an Angel", Paragon of the Amesha) <em>becomes</em> the given creature type(s) until end of
 * turn, replacing all of its other creature types (e.g. Boldwyr Intimidator: "{R}: Target creature
 * becomes a Coward until end of turn."). Registers one timestamped floating {@link GrantSubtypeEffect}
 * per type until end of turn, the first of which strips every other creature type in the layered pass,
 * so a type-adding effect that begins later is kept. Contrast {@link GrantSubtypeToTargetCreatureEffect}, which is
 * permanent and additive ("in addition to its other types").
 *
 * @param subtypes the creature types the target becomes
 * @param subject  who becomes them; only {@link Subjects#target()} and a target player's set target
 */
public record TargetCreatureBecomesSubtypeUntilEndOfTurnEffect(List<CardSubtype> subtypes, PermanentSubject subject)
        implements CardEffect {

    public TargetCreatureBecomesSubtypeUntilEndOfTurnEffect {
        Objects.requireNonNull(subtypes, "subtypes");
        if (subtypes.isEmpty()) {
            throw new IllegalArgumentException("subtypes must not be empty");
        }
        subtypes = List.copyOf(subtypes);
    }

    public TargetCreatureBecomesSubtypeUntilEndOfTurnEffect(CardSubtype subtype, PermanentSubject subject) {
        this(List.of(Objects.requireNonNull(subtype, "subtype")), subject);
    }

    public TargetCreatureBecomesSubtypeUntilEndOfTurnEffect(CardSubtype subtype) {
        this(List.of(Objects.requireNonNull(subtype, "subtype")), Subjects.target());
    }

    public TargetCreatureBecomesSubtypeUntilEndOfTurnEffect(List<CardSubtype> subtypes) {
        this(subtypes, Subjects.target());
    }

    public CardSubtype subtype() {
        return subtypes.getFirst();
    }

    @Override
    public TargetSpec targetSpec() {
        if (subject.declaresPlayerTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        return subject.declaresTarget() && !subject.isSet()
                ? TargetSpec.benign(TargetPredicates.creature()) : TargetSpec.NONE;
    }
}
