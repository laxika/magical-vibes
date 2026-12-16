package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;

/**
 * What a graveyard return gives a card it puts onto the battlefield beyond the card itself (haste, grants, counters, a
 * delayed exile or sacrifice), carried by the card's {@link BattlefieldEntryCard} while its entry batch asks its
 * choices, so a paused batch still gives each of its members the return's riders as they enter.
 *
 * @param effect                    the return: a {@link ReturnCardFromGraveyardEffect}, or another return whose
 *                                  handler gives its riders
 * @param prepared                  whether the riders that apply as it enters were already given to its permanent
 * @param plusOneCountersInstructed whether it was instructed to enter with the return's +1/+1 counters; when not, they
 *                                  are put on it after it enters if their gates hold then
 */
public record GraveyardReturnRiders(CardEffect effect, boolean prepared, boolean plusOneCountersInstructed) {

    /** The riders of {@code effect}, not yet given to the entering permanent. */
    public static GraveyardReturnRiders of(CardEffect effect) {
        return new GraveyardReturnRiders(effect, false, false);
    }

    /** These riders, given to the entering permanent, which was or wasn't instructed to enter with +1/+1 counters. */
    public GraveyardReturnRiders preparedWith(boolean plusOneCounters) {
        return new GraveyardReturnRiders(effect, true, plusOneCounters);
    }

    /**
     * The permanents an Aura this return puts onto the battlefield may enchant, narrowing what its enchant ability allows
     * ("only creatures can be enchanted this way"), {@code null} for no restriction. What it enchants is still chosen
     * by the game rule (CR 303.4f), and only an unrestricted return lets an Aura that enchants a player enchant one.
     */
    public PermanentPredicate hostRestriction() {
        return effect instanceof ReturnCardFromGraveyardEffect returnEffect
                && !(returnEffect.attachmentTarget() instanceof PermanentTruePredicate)
                ? returnEffect.attachmentTarget() : null;
    }
}
