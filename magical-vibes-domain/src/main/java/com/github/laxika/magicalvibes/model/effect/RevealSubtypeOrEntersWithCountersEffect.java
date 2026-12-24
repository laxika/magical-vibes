package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.InCopies;

import java.util.Set;

/**
 * As-enters replacement effect: the controller may reveal a matching card from their hand; if
 * they do, the permanent enters with the specified counters.
 *
 * <p>A card has the static form; the question it asks before the permanent enters (CR 614.12a) carries the paused
 * entry ({@link #forEntry}).
 *
 * @param entryRequest the paused entry the question answers, {@code null} on the card
 */
@InCopies(InCopies.Treatment.COPIED)
public record RevealSubtypeOrEntersWithCountersEffect(Set<CardSubtype> subtypes,
                                                      CounterType counterType,
                                                      int counterCount,
                                                      BattlefieldEntryRequest entryRequest) implements CardEffect {

    public RevealSubtypeOrEntersWithCountersEffect {
        subtypes = Set.copyOf(subtypes);
    }

    public RevealSubtypeOrEntersWithCountersEffect(Set<CardSubtype> subtypes, CounterType counterType,
                                                    int counterCount) {
        this(subtypes, counterType, counterCount, null);
    }

    public RevealSubtypeOrEntersWithCountersEffect(CardSubtype subtype,
                                                    CounterType counterType,
                                                    int counterCount) {
        this(Set.of(subtype), counterType, counterCount);
    }

    /** The question for {@code request}'s entry, paused until it is answered. */
    public RevealSubtypeOrEntersWithCountersEffect forEntry(BattlefieldEntryRequest request) {
        return new RevealSubtypeOrEntersWithCountersEffect(subtypes, counterType, counterCount, request);
    }
}
