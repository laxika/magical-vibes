package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.Objects;

/**
 * {@code player} gains {@code amount} life. The player is {@link Subjects#you()} unless a constructor names another:
 * "target player gains 3 life" is {@code Subjects.targetPlayer()}, "its controller gains life equal to its toughness"
 * (Condemn) {@code Subjects.controllerOf(Subjects.target())}, "each opponent gains 10 life" (Aria of Flame)
 * {@code Subjects.eachOpponent()}. Several players gain in APNAP order.
 *
 * <p>The amount is evaluated once against the stack entry, except for a target player (unless {@code amountForYou}):
 * then it is evaluated for each target player with that player as both the amount's controller and its target
 * ("target player gains X life, where X is the greatest power among creatures they control"), and for {@link Subjects#eachPlayer()}: then each player's
 * amount is evaluated with that player as the amount's controller, every one fixed before the first gain ("the
 * controller of each of those artifacts gains life equal to its mana value" is
 * {@code AmountThisWay(DESTROY, MANA_VALUE).includingUnremoved().controlledByYou()}, Seeds of Innocence), one life-gain
 * event per player.
 *
 * <p>"You and that player each gain that much life" is one gain with
 * {@code Subjects.allOf(Subjects.you(), Subjects.triggeringPlayer())}: when both are the same player, that player gains
 * twice the amount as a single life-gain event (Angel of Destiny's ruling).
 *
 * <p>{@link Subjects#targetPlayer()} declares a benign player target. {@code declaredTarget}, when not {@code null},
 * declares a benign target that only the amount reads while the life goes elsewhere: a player for "gain 2 life for each
 * Mountain target opponent controls" (Renewing Dawn; Keeper of the Light), a creature for "you gain life equal to
 * target creature's power" (Dazzling Reflection, Predator's Rapport, Wall of Reverence). The amount reads the target as
 * the effect resolves; a target that is illegal by then makes the spell or ability not resolve (CR 608.2b). Leave it
 * {@code null} when another effect of the same spell declares the target the amount reads (Chastise's destroy).
 *
 * <p>{@code amountForYou} evaluates the amount once for the effect's controller even when the life goes to target
 * players, so each of them gains the same amount: "any number of target players each gain life equal to the greatest
 * mana value among permanents you control" (Reward the Faithful). Set it with {@link #withAmountForYou()}.
 */
public record GainLifeEffect(DynamicAmount amount, PlayerSubject player,
                             TargetPredicate declaredTarget, boolean amountForYou) implements LifeGainEffect {

    public GainLifeEffect {
        Objects.requireNonNull(player, "player");
    }

    /** {@code player} gains {@code amount} life, where the amount may read a target this effect declares. */
    public GainLifeEffect(DynamicAmount amount, PlayerSubject player, TargetPredicate declaredTarget) {
        this(amount, player, declaredTarget, false);
    }

    /** {@code player} gains {@code amount} life. */
    public GainLifeEffect(DynamicAmount amount, PlayerSubject player) {
        this(amount, player, null);
    }

    /** {@code player} gains {@code amount} life. */
    public GainLifeEffect(int amount, PlayerSubject player) {
        this(new Fixed(amount), player);
    }

    /** You gain {@code amount} life. */
    public GainLifeEffect(DynamicAmount amount) {
        this(amount, Subjects.you(), null);
    }

    /** You gain {@code amount} life, where the amount reads a target this effect declares as {@code declaredTarget}. */
    public GainLifeEffect(DynamicAmount amount, TargetPredicate declaredTarget) {
        this(amount, Subjects.you(), Objects.requireNonNull(declaredTarget, "declaredTarget"));
    }

    /** You gain {@code amount} life. */
    public GainLifeEffect(int amount) {
        this(new Fixed(amount));
    }

    /** This gain with its amount evaluated once for you, not for each target player. */
    public GainLifeEffect withAmountForYou() {
        return new GainLifeEffect(amount, player, declaredTarget, true);
    }

    @Override
    public DynamicAmount lifeGainAmount() {
        return amount;
    }

    @Override
    public PlayerSubject lifeGainingPlayer() {
        return player;
    }

    @Override
    public TargetSpec targetSpec() {
        if (player.declaresTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        return declaredTarget != null ? TargetSpec.benign(declaredTarget) : TargetSpec.NONE;
    }
}
