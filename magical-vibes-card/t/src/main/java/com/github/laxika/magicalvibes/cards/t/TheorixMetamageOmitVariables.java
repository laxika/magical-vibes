package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.v.OmitVariables;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.GraveyardCardThreshold;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;

/** Theorix Metamage // Omit Variables (FRA 156). */
@CardRegistration(set = "FRA", collectorNumber = "156")
public class TheorixMetamageOmitVariables extends Card {

    public TheorixMetamageOmitVariables() {
        setBackFaceCard(new OmitVariables());

        // This creature enters prepared.
        addStaticEffect(new BecomePreparedEffect());

        // Threshold — This creature gets +1/+0 and has flying as long as there are seven or more cards in your graveyard.
        GraveyardCardThreshold threshold = new GraveyardCardThreshold(7, new CardTruePredicate());
        addStaticEffect(new ConditionalEffect(threshold, new StaticBoostEffect(1, 0, Subjects.source())));
        addStaticEffect(new ConditionalEffect(threshold, new GrantKeywordEffect(Keyword.FLYING, Subjects.source())));
    }

    @Override
    public String getBackFaceClassName() {
        return "OmitVariables";
    }
}
