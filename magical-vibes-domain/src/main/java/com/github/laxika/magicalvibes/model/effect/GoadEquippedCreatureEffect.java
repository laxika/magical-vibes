package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * The goaded designation (CR 701.15b) of the permanents matching {@code goaded}, for as long as the ability or rule
 * carrying it lasts: by default the creature this Equipment or Aura is attached to ("enchanted creature is goaded",
 * the Impetus Auras); {@link #matching} for a rule a resolution leaves over a set, judged continuously, such as
 * {@link GrantEffectsToCounterBearersEffect}'s "for as long as that creature has a duty counter on it, it is goaded"
 * (Immortal Obligation). The goading player is the controller of the ability or rule.
 *
 * @param goaded the goaded permanents, judged with the carrying permanent or rule as the source
 */
public record GoadEquippedCreatureEffect(PermanentPredicate goaded)
        implements CombatAttackRequirementEffect, GoadStatusEffect {

    public GoadEquippedCreatureEffect {
        Objects.requireNonNull(goaded, "goaded");
    }

    /** The creature this Equipment or Aura is attached to is goaded. */
    public GoadEquippedCreatureEffect() {
        this(new PermanentIsHostOfSourceAuraPredicate());
    }

    /** The permanents matching {@code goaded} are goaded. */
    public static GoadEquippedCreatureEffect matching(PermanentPredicate goaded) {
        return new GoadEquippedCreatureEffect(goaded);
    }

    @Override
    public PermanentPredicate affectedPredicate() {
        return goaded;
    }

    @Override
    public boolean requiresAttackAtOtherPlayerIfAble() {
        return true;
    }

    @Override
    public boolean makesGoaded() {
        return true;
    }
}
