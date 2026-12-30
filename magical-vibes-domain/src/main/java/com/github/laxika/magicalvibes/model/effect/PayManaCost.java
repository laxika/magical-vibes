package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

/**
 * "Pay {cost}" as the payable side of a {@link UnlessPaysEffect}. Because paying mana is
 * inherently a choice, it is only meaningful with {@code optional = true} ("you may pay {cost};
 * if you don't, [penalty]"). Used by Force of Nature ("pay {G}{G}{G}{G} or take 8 damage"), and as the
 * ransom of an {@link UnlessPaysEffect} ("counter target spell unless its controller pays {3}").
 *
 * <p>When {@code genericReduction} is non-null it is evaluated at resolution time and subtracted
 * from the generic portion of {@code manaCost} (floored at 0) — "this cost is reduced by {2} for
 * each basic land type among lands you control" (Draco).
 *
 * <p>When {@code genericIncrease} is non-null it is evaluated at resolution time and added to the
 * generic portion of {@code manaCost} — "pay {1} for each other creature you control"
 * (Fettergeist, base {@code "{0}"}).
 *
 * <p>When {@code forCumulativeUpkeep} is true, payment may spend cumulative-upkeep-only mana
 * (Adarkar Unicorn / Snowfall restriction).
 *
 * <p>When {@code lifeAmount} &gt; 0, accepting also pays that much life (Infernal Darkness:
 * "Pay {B} and 1 life" cumulative upkeep — total life = life-per-age × age counters).
 *
 * <p>When {@code announcedX} is true the cost is {@code "{X}"}, X being the value announced as the spell or ability was
 * put on the stack ({@link #x()}: Condescend, Power Sink, "unless its controller pays {X}"); mana that can be spent only
 * on costs with {X} pays it (Rosheen Meanderer).
 *
 * @param manaCost             base mana cost string like {@code "{G}{G}{G}{G}"} or {@code "{10}"}
 * @param genericReduction     generic-mana reduction applied at resolution, or {@code null} for none
 * @param genericIncrease      generic-mana increase applied at resolution, or {@code null} for none
 * @param forCumulativeUpkeep  whether this payment is a cumulative upkeep cost
 * @param lifeAmount           additional life to pay with the mana (0 for mana-only costs)
 * @param useSourceManaCost    whether to use the source permanent's mana cost at resolution
 * @param announcedX           whether the cost is {X}, the announced X
 * @param useTriggeringSpellManaCost whether the cost is the mana cost of the spell that caused the trigger, read as it
 *                             resolves ({@link #ofTriggeringSpell()})
 * @param timesPaid            how many times {@code manaCost} is paid, read as the effect resolves ("{G} for each wind
 *                             counter on it": {@link #perAmount}), or {@code null} for once
 * @param useObjectManaCost    whether the cost is the mana cost of the object "for each [object] … unless" asks about,
 *                             read as it is asked ({@link #ofObjectAskedAbout()})
 */
public record PayManaCost(
        String manaCost, DynamicAmount genericReduction, DynamicAmount genericIncrease,
        boolean forCumulativeUpkeep, int lifeAmount, boolean useSourceManaCost, boolean announcedX,
        boolean useTriggeringSpellManaCost, DynamicAmount timesPaid, boolean useObjectManaCost)
        implements CostEffect {

    public PayManaCost {
        if (timesPaid != null && (genericReduction != null || genericIncrease != null || useSourceManaCost
                || announcedX || useTriggeringSpellManaCost || lifeAmount != 0 || useObjectManaCost)) {
            throw new IllegalArgumentException("A cost paid once for each of an amount has nothing else to read");
        }
        if (useObjectManaCost && (manaCost != null || genericIncrease != null
                || useSourceManaCost || announcedX || useTriggeringSpellManaCost || lifeAmount != 0)) {
            throw new IllegalArgumentException("The mana cost of the object asked about is only reduced");
        }
    }

    public PayManaCost(String manaCost, DynamicAmount genericReduction, DynamicAmount genericIncrease,
                       boolean forCumulativeUpkeep, int lifeAmount, boolean useSourceManaCost, boolean announcedX,
                       boolean useTriggeringSpellManaCost, DynamicAmount timesPaid) {
        this(manaCost, genericReduction, genericIncrease, forCumulativeUpkeep, lifeAmount, useSourceManaCost,
                announcedX, useTriggeringSpellManaCost, timesPaid, false);
    }

    public PayManaCost(String manaCost, DynamicAmount genericReduction, DynamicAmount genericIncrease,
                       boolean forCumulativeUpkeep, int lifeAmount, boolean useSourceManaCost, boolean announcedX,
                       boolean useTriggeringSpellManaCost) {
        this(manaCost, genericReduction, genericIncrease, forCumulativeUpkeep, lifeAmount, useSourceManaCost,
                announcedX, useTriggeringSpellManaCost, null);
    }

    public PayManaCost(String manaCost, DynamicAmount genericReduction, DynamicAmount genericIncrease,
                       boolean forCumulativeUpkeep, int lifeAmount, boolean useSourceManaCost, boolean announcedX) {
        this(manaCost, genericReduction, genericIncrease, forCumulativeUpkeep, lifeAmount, useSourceManaCost,
                announcedX, false);
    }

    public PayManaCost(String manaCost, DynamicAmount genericReduction, DynamicAmount genericIncrease,
                       boolean forCumulativeUpkeep, int lifeAmount, boolean useSourceManaCost) {
        this(manaCost, genericReduction, genericIncrease, forCumulativeUpkeep, lifeAmount, useSourceManaCost, false);
    }

    public PayManaCost(String manaCost) {
        this(manaCost, null, null, false, 0, false);
    }

    public PayManaCost(String manaCost, DynamicAmount genericReduction) {
        this(manaCost, genericReduction, null, false, 0, false);
    }

    public PayManaCost(String manaCost, DynamicAmount genericReduction, boolean forCumulativeUpkeep, int lifeAmount) {
        this(manaCost, genericReduction, null, forCumulativeUpkeep, lifeAmount, false);
    }

    /** "Pay {base} plus {1} per …" — the increase is evaluated when the ability resolves. */
    public static PayManaCost withGenericIncrease(String manaCost, DynamicAmount genericIncrease) {
        return new PayManaCost(manaCost, null, genericIncrease, false, 0, false);
    }

    /** "Pay its mana cost" — the source permanent's current mana cost is used at resolution. */
    public static PayManaCost forSourceManaCost() {
        return new PayManaCost(null, null, null, false, 0, true);
    }

    /** "Pay {X}", X announced as the spell or ability was put on the stack. */
    public static PayManaCost x() {
        return new PayManaCost("{X}", null, null, false, 0, false, true);
    }

    /**
     * "Pay that spell's mana cost" (Ice Cave): the mana cost of the spell that caused the trigger, as it is on the stack
     * or as it last was there, with its announced X, without cost increases or reductions (Ice Cave's ruling). A spell
     * cast face down has no mana cost (CR 708.2), and a spell with no mana cost can't have it paid (CR 118.6); {0} can
     * always be paid (CR 118.3a).
     */
    public static PayManaCost ofTriggeringSpell() {
        return new PayManaCost(null, null, null, false, 0, false, false, true);
    }

    /**
     * "Unless they pay that creature's mana cost" (Tariff): the mana cost of the object a
     * {@link UnlessPaysEffect#forEach} asks about, read as it is asked, as that permanent is on the battlefield, an {X}
     * in it being 0 (Tariff's ruling: its actual mana cost, colors included). A
     * face-down permanent has no mana cost (CR 708.2), and no mana cost can't be paid (CR 118.6). Only a
     * "for each [object] … unless" reads it.
     */
    public static PayManaCost ofObjectAskedAbout() {
        return ofObjectAskedAbout(null);
    }

    /** "Unless you pay its mana cost reduced by {2}" (Flash): {@link #ofObjectAskedAbout()}, its generic mana reduced. */
    public static PayManaCost ofObjectAskedAbout(DynamicAmount genericReduction) {
        return new PayManaCost(null, genericReduction, null, false, 0, false, false, false, null, true);
    }

    /**
     * "Pay {@code symbols} for each …": {@code symbols} ("{G}") paid {@code amount} times, the amount read as the effect
     * resolves ("unless you pay {G} for each wind counter on it", Cyclone); {0} when the amount is 0.
     */
    public static PayManaCost perAmount(String symbols, DynamicAmount amount) {
        return new PayManaCost(symbols, null, null, false, 0, false, false, false,
                java.util.Objects.requireNonNull(amount, "amount"));
    }

    @Override
    public int lifePaid(int currentLife) {
        return lifeAmount;
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.resource(CostAction.PAY_MANA);
    }
}
