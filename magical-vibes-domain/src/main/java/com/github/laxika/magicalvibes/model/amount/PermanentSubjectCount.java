package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.effect.PermanentSubject;

import java.util.Objects;

/**
 * The number of permanents {@code permanents} names on the battlefield as the effect resolves: "cards equal to the number
 * of Curses attached to that player" is {@code Subjects.attachedToPlayers(triggeringPlayer(), curse)} counted (Curse of
 * Surveillance). Read against the resolving stack entry; 0 without one.
 *
 * @param permanents the permanents to count
 */
public record PermanentSubjectCount(PermanentSubject permanents) implements DynamicAmount {

    public PermanentSubjectCount {
        Objects.requireNonNull(permanents, "permanents");
    }
}
