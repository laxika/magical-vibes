package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.GraveyardCardThreshold;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;

/** Void Extrapolator // Omit Variables (FRA 70). */
@CardRegistration(set = "FRA", collectorNumber = "70")
public class VoidExtrapolatorOmitVariables extends Card {

    public VoidExtrapolatorOmitVariables() {
        setBackFaceCard(new OmitVariables());

        // This creature enters prepared.
        addStaticEffect(new BecomePreparedEffect());

        // Threshold — This creature gets +1/+1 as long as there are seven or more cards in your graveyard.
        addStaticEffect(new ConditionalEffect(
                new GraveyardCardThreshold(7, new CardTruePredicate()),
                new StaticBoostEffect(1, 1, Subjects.source())));
    }

    @Override
    public String getBackFaceClassName() {
        return "OmitVariables";
    }
}
