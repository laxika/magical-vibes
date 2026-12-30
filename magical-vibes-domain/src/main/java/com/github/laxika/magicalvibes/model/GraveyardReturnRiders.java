package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;

/**
 * What a graveyard return gives a card it puts onto the battlefield beyond the card itself (grants, counters), carried by the card's {@link BattlefieldEntryCard} while its entry batch asks its
 * choices, so a paused batch still gives each of its members the return's riders as they enter.
 *
 * @param effect                    the return: a {@link ReturnCardFromGraveyardEffect}, or another return whose
 *                                  handler gives its riders
 * @param prepared                  whether the riders that apply as it enters were already given to its permanent
 */
public record GraveyardReturnRiders(CardEffect effect, boolean prepared) {

    /** The riders of {@code effect}, not yet given to the entering permanent. */
    public static GraveyardReturnRiders of(CardEffect effect) {
        return new GraveyardReturnRiders(effect, false);
    }

    /** These riders, given to the entering permanent. */
    public GraveyardReturnRiders given() {
        return new GraveyardReturnRiders(effect, true);
    }
}
