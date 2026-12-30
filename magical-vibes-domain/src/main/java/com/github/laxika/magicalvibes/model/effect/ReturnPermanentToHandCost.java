package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CountWords;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;

/**
 * Cost: return matching permanents to their owner's hand. As an additional cost to cast a spell it is one permanent
 * the caster controls, named by the cost's {@code CostPayment} and returned before mana is paid. As
 * an activation cost ("Return two lands you control to their owner's hand: …") the activator chooses {@code count}
 * permanents they control as the ability is activated, the source among them when it matches. As the ransom of an
 * {@code UnlessPaysEffect} ("sacrifice it unless you return an artifact you control to its owner's hand") the payer
 * chooses them as the effect resolves: ones they control, or, with {@code anyController}, any matching permanent on
 * the battlefield ("unless you return an enchantment to its owner's hand": not targeted, so an opponent's or an
 * untargetable one may be returned). With {@code anyNumber} it is a spell's additional cost returning any number of
 * matching permanents the caster controls, zero included, the number returned becoming the spell's X ("return X Swamps
 * you control to their owner's hand", Infernal Harvest: X is the number returned, so announcing X and returning that
 * many are one choice); the chosen permanents are those the cost's {@code CostPayment} names.
 *
 * @param filter                      the permanents that may be returned, judged by their current characteristics
 *                                    (CR 613)
 * @param description                 the noun prompts and log lines name: singular for one permanent ("artifact you
 *                                    control", "another creature you control"), plural for several ("basic lands you
 *                                    control"); {@code null} for "permanent you control"
 * @param anyController               whether a permanent any player controls may be returned (a resolution ransom
 *                                    only)
 * @param count                       how many are returned ("return two Forests you control to their owner's hand"),
 *                                    all of them by the one instruction; more than one as an activation cost, a
 *                                    resolution ransom or a cost a casting option lists ("return two Islands you
 *                                    control"), not as a spell's own additional cost
 * @param tracksReturnedPermanent     whether the returned permanent is kept on the ability's stack entry, so
 *                                    {@code Subjects.paidAsCost()} names it as it last existed on the battlefield
 *                                    (CR 608.2h: "unless that land had a nonbasic land type"); a single
 *                                    activation-cost return only
 * @param anyNumber                   whether any number of matching permanents the payer controls are returned instead
 *                                    of {@code count} (which is then 1); a spell's additional cost only
 */
public record ReturnPermanentToHandCost(PermanentPredicate filter, @RulesTextLabel String description, boolean anyController,
                                        int count, boolean tracksReturnedPermanent, boolean anyNumber)
        implements CostEffect {

    private static final PermanentPredicate PERMANENT_FILTER = new PermanentTruePredicate();

    public ReturnPermanentToHandCost {
        if (count < 1) {
            throw new IllegalArgumentException("count must be positive");
        }
        if (tracksReturnedPermanent && (count > 1 || anyController)) {
            throw new IllegalArgumentException("Tracking the returned permanent is for one permanent the payer controls");
        }
        if (anyNumber && (count != 1 || anyController || tracksReturnedPermanent)) {
            throw new IllegalArgumentException("Any number is of the payer's own permanents, with no count or tracking");
        }
    }

    public ReturnPermanentToHandCost(PermanentPredicate filter, String description, boolean anyController,
                                     int count, boolean tracksReturnedPermanent) {
        this(filter, description, anyController, count, tracksReturnedPermanent, false);
    }

    public ReturnPermanentToHandCost(PermanentPredicate filter, String description, boolean anyController) {
        this(filter, description, anyController, 1, false);
    }

    public ReturnPermanentToHandCost(PermanentPredicate filter) {
        this(filter, null, false);
    }

    public ReturnPermanentToHandCost() {
        this(PERMANENT_FILTER);
    }

    /** "Return a {@code description} to its owner's hand", one the payer controls. */
    public static ReturnPermanentToHandCost youControl(PermanentPredicate filter, String description) {
        return new ReturnPermanentToHandCost(filter, description, false);
    }

    /**
     * "Return {@code count} {@code description} to their owner's hand" ("two Forests you control", "three basic lands
     * you control"), the payer's own; {@code description} is the plural noun, or the singular one when {@code count}
     * is 1.
     */
    public static ReturnPermanentToHandCost youControl(int count, PermanentPredicate filter, String description) {
        return new ReturnPermanentToHandCost(filter, description, false, count, false);
    }

    /**
     * "Return any number of [permanents matching {@code filter}] you control to their owner's hand" as a spell's
     * additional cost, the number returned becoming the spell's X ("return X Swamps you control", Infernal Harvest).
     */
    public static ReturnPermanentToHandCost anyNumberYouControl(PermanentPredicate filter) {
        return new ReturnPermanentToHandCost(filter, null, false, 1, false, true);
    }

    /** "Return a {@code description} to its owner's hand", any player's ("return an enchantment"). */
    public static ReturnPermanentToHandCost anyPlayers(PermanentPredicate filter, String description) {
        return new ReturnPermanentToHandCost(filter, description, true);
    }

    /** This cost, keeping the returned permanent on the ability's stack entry (see the record component). */
    public ReturnPermanentToHandCost withReturnedPermanentTracked() {
        return new ReturnPermanentToHandCost(filter, description, anyController, count, true, anyNumber);
    }

    @Override
    public boolean tracksChosenPermanents() {
        return tracksReturnedPermanent;
    }

    /** True when this returns several permanents (a count above one or any number), chosen and paid as a group. */
    public boolean multiple() {
        return count > 1 || anyNumber;
    }

    @Override
    public PermanentPredicate consumedPermanentFilter() {
        return filter;
    }

    /** What this returns, as a sentence names it: "a land you control", "two lands you control". */
    public String phrase() {
        if (multiple()) {
            return (anyNumber ? "any number of" : CountWords.of(count)) + " "
                    + (description == null ? "permanents you control" : description);
        }
        return CountWords.withArticle(description == null ? "permanent you control" : description);
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.permanents(CostAction.RETURN_TO_HAND, "Return " + phrase(),
                anyNumber ? PaidWith.OPEN : count, multiple() ? Takes.ANY : Takes.ONE);
    }
}
