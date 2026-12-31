package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * Has permanents already on the battlefield become attacking: by default the ability's source, attacking what its
 * controller chooses among the players, planeswalkers and battles the triggering opponent is attacking (Tahngarth, First
 * Mate), or what {@code permanents} names, attacking the player {@code attacked} names ("tap it, and it's attacking
 * that player", Midnight Crusader Shuttle). One that isn't a creature doesn't attack. What a permanent put onto the
 * battlefield attacking attacks is part of its entry instead ({@code Permanent.enterAttacking} before it enters,
 * CR 508.4).
 *
 * @param permanents what becomes attacking
 * @param attacked   the player it attacks; {@code null} for the choice among what the triggering opponent attacks
 */
public record MakeChosenPermanentAttackingEffect(PermanentSubject permanents, PlayerSubject attacked)
        implements CardEffect {

    public MakeChosenPermanentAttackingEffect {
        Objects.requireNonNull(permanents, "permanents");
        if (attacked == null && !(permanents instanceof PermanentSubject.Source)) {
            throw new IllegalArgumentException("What it attacks is chosen for the source alone: " + permanents);
        }
        if (permanents.declaresTarget() || attacked != null && attacked.declaresTarget()) {
            throw new IllegalArgumentException("Neither what attacks nor whom it attacks is a target");
        }
    }

    public MakeChosenPermanentAttackingEffect() {
        this(Subjects.source(), null);
    }
}
