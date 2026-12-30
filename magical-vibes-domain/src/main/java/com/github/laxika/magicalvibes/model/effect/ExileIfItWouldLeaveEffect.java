package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Permanent;

import java.util.Objects;

/**
 * "If it would leave the battlefield, exile it instead of putting it anywhere else" about the permanents
 * {@code permanents} names ("that creature" of a return: {@code Subjects.returned()}): a replacement effect of the
 * resolving spell or ability (CR 614.1a), no ability of theirs, so it stays when they lose their abilities
 * ({@link Permanent#isExileIfLeavesBattlefield()}). "It gains 'If this permanent would leave ...'" is
 * {@link ExileIfLeavesBattlefieldEffect} granted.
 */
public record ExileIfItWouldLeaveEffect(PermanentSubject permanents) implements CardEffect {

    public ExileIfItWouldLeaveEffect {
        Objects.requireNonNull(permanents, "permanents");
        if (permanents.declaresTarget()) {
            throw new IllegalArgumentException("It is named, not targeted: " + permanents);
        }
    }
}
