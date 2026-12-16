package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;

/**
 * What a graveyard return gives a card it puts onto the battlefield beyond the card itself (haste, grants, counters, a
 * delayed exile or sacrifice), carried by the card's {@link BattlefieldEntryCard} while its entry batch asks its
 * choices, so a paused batch still gives each of its members the return's riders as they enter.
 *
 * @param effect                    the return
 * @param prepared                  whether the riders that apply as it enters were already given to its permanent
 * @param plusOneCountersInstructed whether it was instructed to enter with the return's +1/+1 counters; when not, they
 *                                  are put on it after it enters if their gates hold then
 */
public record GraveyardReturnRiders(ReturnCardFromGraveyardEffect effect, boolean prepared,
                                    boolean plusOneCountersInstructed) {

    /** The riders of {@code effect}, not yet given to the entering permanent. */
    public static GraveyardReturnRiders of(ReturnCardFromGraveyardEffect effect) {
        return new GraveyardReturnRiders(effect, false, false);
    }

    /** These riders, given to the entering permanent, which was or wasn't instructed to enter with +1/+1 counters. */
    public GraveyardReturnRiders preparedWith(boolean plusOneCounters) {
        return new GraveyardReturnRiders(effect, true, plusOneCounters);
    }
}
