package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ODY", collectorNumber = "138")
public class Frightcrawler extends Card {

    public Frightcrawler() {
        Condition threshold = Conditions.cardsInGraveyardAtLeast(7);
        addStaticEffect(new ConditionalEffect(threshold, new StaticBoostEffect(2, 2, Subjects.source())));
        addStaticEffect(CantAttackOrBlockUnlessEffect.block(new NotCondition(threshold), "fewer than seven cards in your graveyard"));
    }
}
