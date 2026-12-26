package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ODY", collectorNumber = "258")
@CardRegistration(set = "EMA", collectorNumber = "179")
@CardRegistration(set = "MH1", collectorNumber = "174")
public class NimbleMongoose extends Card {

    public NimbleMongoose() {
        // Threshold — This creature gets +2/+2 as long as there are seven or more cards in your graveyard.
        addStaticEffect(new ConditionalEffect(Conditions.cardsInGraveyardAtLeast(7),
                new StaticBoostEffect(2, 2, Subjects.source())));
    }
}
