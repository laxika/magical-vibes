package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * Grants a regeneration shield (CR 701.19a): a floating {@code RegenerationShield} on the permanent until end of turn.
 * <p>
 * {@code opponentMayDrawOnRegenerate} is Soldevi Sentry's rider: "When it regenerates this way, that
 * player may draw a card." The draw is owed only when the shield is actually spent, so it rides on
 * the shield (rider {@code OPPONENT_DRAW}, naming the opponent) rather than resolving with the
 * ability — a sibling {@code TargetOpponentMayDrawCardEffect} would hand over the card even if the
 * creature never regenerated.
 * <p>
 * {@code putMinusOneCounterOnRegenerate} is Matopi Golem's rider: "When it regenerates this way,
 * put a -1/-1 counter on it." Same shield-tagging pattern (rider {@code MINUS_ONE_COUNTER}).
 * <p>
 * {@code putPlusOnePlusOneCounterOnRegenerate} is Skeleton Scavengers' rider: "When it regenerates
 * this way, put a +1/+1 counter on it." Same shield-tagging pattern (rider {@code PLUS_ONE_COUNTER}).
 * <p>
 * {@code regeneratesEnchantedCreature} is for an ability that regenerates the creature the source is
 * attached to even though the source is not necessarily an Aura right now — Nurturing Licid keeps
 * "{G}: Regenerate enchanted creature" while it is still a creature, where the ability simply does
 * nothing. Plain Auras (Regeneration, Carapace) do not need the flag: the execution service already
 * redirects a self-targeting regenerate on an Aura or Equipment to the attached creature.
 * <p>
 * {@code gainControlOnRegenerate} is Debt of Loyalty's rider: "You gain control of that creature if
 * it regenerates this way." Same shield-tagging pattern (rider {@code GAIN_CONTROL}); control goes to the
 * shield's controller, this spell's controller.
 * <p>
 * {@code permanents}, when set ({@link #each}), names the permanents regenerated instead of the source or target: "regenerate
 * each creature you control" is {@code each(creaturesYouControl())}, "regenerate all Werewolf creatures you control"
 * {@code each(controlledBy(you(), Werewolf creature))}, and "also regenerate each other creature you control" after
 * "regenerate target creature" {@code each(except(creaturesYouControl(), targetDeclaredElsewhere()))} (Dark Dabbling).
 * The set is found once as the effect resolves (CR 608.2h) and each permanent in it gets its own plain shield
 * (CR 701.19a); it declares no target and takes none of the riders.
 */
public record RegenerateEffect(
        boolean targetsPermanent,
        boolean opponentMayDrawOnRegenerate,
        boolean putMinusOneCounterOnRegenerate,
        boolean regeneratesEnchantedCreature,
        boolean gainControlOnRegenerate,
        boolean putPlusOnePlusOneCounterOnRegenerate,
        PermanentSubject permanents
) implements RegenerationEffect, AttachedPermanentSelfTargetingEffect {

    public RegenerateEffect {
        if (permanents != null && (targetsPermanent || opponentMayDrawOnRegenerate || putMinusOneCounterOnRegenerate
                || regeneratesEnchantedCreature || gainControlOnRegenerate || putPlusOnePlusOneCounterOnRegenerate)) {
            throw new IllegalArgumentException("A regenerated set takes no target and no rider: " + permanents);
        }
        if (permanents != null && permanents.declaresTarget()) {
            throw new IllegalArgumentException("A regenerated set declares no target: " + permanents);
        }
    }

    public RegenerateEffect(boolean targetsPermanent,
                            boolean opponentMayDrawOnRegenerate,
                            boolean putMinusOneCounterOnRegenerate,
                            boolean regeneratesEnchantedCreature,
                            boolean gainControlOnRegenerate,
                            boolean putPlusOnePlusOneCounterOnRegenerate) {
        this(targetsPermanent, opponentMayDrawOnRegenerate, putMinusOneCounterOnRegenerate,
                regeneratesEnchantedCreature, gainControlOnRegenerate, putPlusOnePlusOneCounterOnRegenerate, null);
    }

    public RegenerateEffect() {
        this(false, false, false, false, false, false);
    }

    /** "Regenerate each creature you control": each permanent {@code permanents} names gets a shield. */
    public static RegenerateEffect each(PermanentSubject permanents) {
        return new RegenerateEffect(false, false, false, false, false, false,
                Objects.requireNonNull(permanents, "permanents"));
    }

    public RegenerateEffect(boolean targetsPermanent) {
        this(targetsPermanent, false, false, false, false, false);
    }

    public RegenerateEffect(boolean targetsPermanent, boolean opponentMayDrawOnRegenerate) {
        this(targetsPermanent, opponentMayDrawOnRegenerate, false, false, false, false);
    }

    public RegenerateEffect(boolean targetsPermanent,
                            boolean opponentMayDrawOnRegenerate,
                            boolean putMinusOneCounterOnRegenerate) {
        this(targetsPermanent, opponentMayDrawOnRegenerate, putMinusOneCounterOnRegenerate, false, false, false);
    }

    /** Matopi Golem: regenerate self; put a -1/-1 counter only when the shield is spent. */
    public static RegenerateEffect withMinusOneCounterOnRegenerate() {
        return new RegenerateEffect(false, false, true, false, false, false);
    }

    /** Skeleton Scavengers: regenerate self; put a +1/+1 counter only when the shield is spent. */
    public static RegenerateEffect withPlusOnePlusOneCounterOnRegenerate() {
        return new RegenerateEffect(false, false, false, false, false, true);
    }

    /** Nurturing Licid: regenerate the attached creature, or nothing while unattached. */
    public static RegenerateEffect enchantedCreature() {
        return new RegenerateEffect(false, false, false, true, false, false);
    }

    /** Debt of Loyalty: regenerate target creature; gain control of it only when the shield is spent. */
    public static RegenerateEffect withGainControlOnRegenerate() {
        return new RegenerateEffect(true, false, false, false, true, false);
    }

    @Override
    public TargetSpec targetSpec() {
        if (permanents != null) {
            return TargetSpec.NONE;
        }
        if (targetsPermanent) {
            return TargetSpec.benign(TargetPredicates.permanent());
        }
        return regeneratesEnchantedCreature
                ? TargetSpec.NONE
                : new TargetSpec(null, false, null, true, 1);
    }
}
