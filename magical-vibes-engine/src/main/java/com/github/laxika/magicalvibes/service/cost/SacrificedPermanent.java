package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;

import java.util.UUID;

/**
 * A permanent chosen to pay a sacrifice cost, as it was on the battlefield just before it was sacrificed: what "the
 * sacrificed creature" reads once it is gone (CR 608.2h).
 *
 * @param permanentId       the permanent
 * @param card              its card with the characteristics it had on the battlefield (types, subtypes, colors), the
 *                          card its "whenever you sacrifice" abilities see
 * @param permanentSnapshot a copy of the permanent, its last-known subtypes kept (counters, attachments)
 * @param manaValue         its mana value
 * @param power             its power, negative if it was
 * @param toughness         its toughness
 */
public record SacrificedPermanent(UUID permanentId, Card card, Permanent permanentSnapshot, int manaValue, int power,
                                  int toughness) {

    /** The id of the card of the permanent. */
    public UUID cardId() {
        return card.getId();
    }
}
