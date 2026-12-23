package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithSourcePredicate;

/**
 * As this creature enters, its controller may reveal any number of other cards from their hand that match {@code filter};
 * it enters with {@code countersPerCard} +1/+1 counters for each. {@code mayRevealCardsEnteringTogether} is whether
 * cards entering the battlefield at the same time from that hand can be revealed: the amplify keyword forbids it
 * (CR 702.38a, {@link #amplify}), Arsenal Thresher's wording doesn't.
 */
public record AmplifyEffect(int countersPerCard, CardPredicate filter,
                            boolean mayRevealCardsEnteringTogether) implements ReplacementEffect {

    /** "Amplify {@code countersPerCard}": reveals cards sharing a creature type with it as it enters (CR 702.38a). */
    public static AmplifyEffect amplify(int countersPerCard) {
        return new AmplifyEffect(countersPerCard, new CardSharesCreatureTypeWithSourcePredicate(), false);
    }
}
