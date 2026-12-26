package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ODY", collectorNumber = "241")
public class GorillaTitan extends Card {

    public GorillaTitan() {
        // This creature gets +4/+4 as long as there are no cards in your graveyard.
        addStaticEffect(new ConditionalEffect(
                new NotCondition(Conditions.cardsInGraveyardAtLeast(1)),
                new StaticBoostEffect(4, 4, Subjects.source())));
    }
}
