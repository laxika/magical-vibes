package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardPowerToughnessModifier;
import com.github.laxika.magicalvibes.model.GameData;

/** Stores perpetual P/T changes without mutating frozen card objects. */
public final class PerpetualCardPowerToughnessSupport {

    private PerpetualCardPowerToughnessSupport() {
    }

    /**
     * Adds the change to {@code card}, a physical card: for a permanent, its original card, which keeps the change in
     * every zone, and not the card of the copy or face it shows.
     */
    public static void remember(GameData gameData, Card card, int powerBoost, int toughnessBoost) {
        if (card == null || powerBoost == 0 && toughnessBoost == 0) {
            return;
        }
        gameData.perpetualCardPowerToughnessModifiers.merge(
                card.getId(),
                new CardPowerToughnessModifier(powerBoost, toughnessBoost),
                (current, added) -> current.add(added.power(), added.toughness()));
    }

}
