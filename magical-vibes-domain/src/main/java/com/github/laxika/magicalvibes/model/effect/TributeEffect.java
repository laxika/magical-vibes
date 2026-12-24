package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.InCopies;

/**
 * Tribute N (CR 702.104a): as this creature enters, its controller chooses an opponent, who may put N additional
 * +1/+1 counters on it as it enters. The opponent answers before the creature enters (CR 614.12a), and the counters
 * they put are their own placement during the entry.
 *
 * <p>A card has the static form ({@link #TributeEffect(int)}); the question it asks carries the paused entry
 * ({@link #forEntry}).
 *
 * @param counterCount the number of additional +1/+1 counters required to pay tribute
 * @param entryRequest the paused entry the question answers, {@code null} on the card
 */
@InCopies(InCopies.Treatment.COPIED)
public record TributeEffect(int counterCount, BattlefieldEntryRequest entryRequest) implements ReplacementEffect {

    public TributeEffect(int counterCount) {
        this(counterCount, null);
    }

    /** The question for {@code request}'s entry, paused until it is answered. */
    public TributeEffect forEntry(BattlefieldEntryRequest request) {
        return new TributeEffect(counterCount, request);
    }
}
