package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "JUD", collectorNumber = "104")
public class AnuridBarkripper extends Card {

    public AnuridBarkripper() {
        addStaticEffect(new ConditionalEffect(
                Conditions.cardsInGraveyardAtLeast(7),
                new StaticBoostEffect(2, 2, Subjects.source())));
    }
}
