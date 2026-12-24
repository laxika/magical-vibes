package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.InCopies;

/**
 * Carries the parked battlefield entry through the choices of
 * {@link DiscardCreatureCardsAsEntersForKeywordCountersEffect}: the number-of-cards prompt and the
 * discards that follow it. Never part of a card; created while the permanent is entering.
 */
@InCopies(InCopies.Treatment.COPIED)
public record AsEntersDiscardEntry(BattlefieldEntryRequest entryRequest,
                                   DiscardCreatureCardsAsEntersForKeywordCountersEffect effect)
        implements CardEffect {
}
