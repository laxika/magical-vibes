package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;

import java.util.List;

/**
 * For each listed keyword found on a creature card in the controller's graveyard, puts one
 * matching keyword counter on a creature that controller chooses, then puts that many +1/+1
 * counters on the source.
 *
 * @param counterTypes the kinds still to look at, in order
 * @param countersPut  how many counters were already put this way, while the effect goes on after some of them; 0 on a
 *                     card
 */
public record PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffect(
        List<CounterType> counterTypes, int countersPut) implements CardEffect {

    public PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffect {
        counterTypes = List.copyOf(counterTypes);
    }

    public PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffect(
            List<CounterType> counterTypes) {
        this(counterTypes, 0);
    }
}
