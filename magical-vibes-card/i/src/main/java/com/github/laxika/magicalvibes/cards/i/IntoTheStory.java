package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;

@CardRegistration(set = "ELD", collectorNumber = "50")
@CardRegistration(set = "FIC", collectorNumber = "266")
public class IntoTheStory extends Card {

    public IntoTheStory() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.cardsInGraveyardAtLeast(7)), new ReduceOwnCastCostEffect(new Fixed(3))));
        addSpellEffect(new DrawCardEffect(4));
    }
}
