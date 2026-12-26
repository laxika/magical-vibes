package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ODY", collectorNumber = "123")
public class ChildhoodHorror extends Card {

    public ChildhoodHorror() {
        var threshold = Conditions.cardsInGraveyardAtLeast(7);
        addStaticEffect(new ConditionalEffect(threshold,
                new StaticBoostEffect(2, 2, Subjects.source())));
        addStaticEffect(CantAttackOrBlockUnlessEffect.block(
                new NotCondition(threshold), "there are fewer than seven cards in your graveyard"));
    }
}
