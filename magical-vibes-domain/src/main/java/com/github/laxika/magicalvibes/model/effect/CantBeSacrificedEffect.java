package com.github.laxika.magicalvibes.model.effect;

/**
 * "[This permanent] can't be sacrificed": printed, granted, an attachment's, or floated on a permanent as a rule
 * ({@link ApplyRuleToPermanentEffect}: "it can't be sacrificed this turn", Slicer, Hired Muscle).
 *
 * @param byWhom the players who can't sacrifice it. Only a floated rule may name fewer than everybody: "you can't
 *               sacrifice those creatures this turn" (Call for Aid) is {@link Subjects#you()}, the controller of the
 *               effect, so another player who controls the permanent may still sacrifice it
 */
public record CantBeSacrificedEffect(PlayerSubject byWhom) implements CardEffect {

    /** "[This permanent] can't be sacrificed", whoever controls it. */
    public CantBeSacrificedEffect() {
        this(Subjects.eachPlayer());
    }
}
