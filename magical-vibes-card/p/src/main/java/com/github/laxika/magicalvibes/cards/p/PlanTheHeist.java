package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;

@CardRegistration(set = "OTJ", collectorNumber = "62")
public class PlanTheHeist extends Card {

    public PlanTheHeist() {
        addCastingOption(new AlternateHandCast("{3}{U}"));
        addSpellEffect(new ConditionalEffect(Conditions.noCardsInHand(), new SurveilEffect(3)));
        addSpellEffect(new DrawCardEffect(3));
    }
}
