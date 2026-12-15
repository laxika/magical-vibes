package com.github.laxika.magicalvibes.networking.model;

import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.Takes;

/**
 * One cost of a cast the client names objects for, as the engine lists it: the cast request's payment names it by
 * {@code key}, which the client echoes and never builds, with the objects the player picks for it.
 *
 * @param key            the key the cast request's payment names the cost by
 * @param label          what the cost asks for, as the player reads it
 * @param action         what the cost does with the objects its payment names, by which the client picks the cost
 *                       it collects objects for
 * @param count          how many objects the cost asks for, or 0 when the player picks how many
 * @param permanents     how many permanents the payment may name
 * @param handCards      how many hand cards the payment may name
 * @param graveyardCards how many graveyard cards the payment may name
 */
public record CostPartView(CostKey key, String label, CostAction action, int count, Takes permanents,
                           Takes handCards, Takes graveyardCards) {
}
