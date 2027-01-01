package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MID", collectorNumber = "86")
@CardRegistration(set = "DBL", collectorNumber = "86")
public class BatWhisperer extends Card {

    public BatWhisperer() {
        // When this creature enters, if an opponent lost life this turn, create a 1/1 black Bat creature token with flying.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.anOpponent(Conditions.lostLifeThisTurn())),
                CreateTokenEffect.creature("Bat", 1, 1, CardColor.BLACK, CardSubtype.BAT).withKeywords(Keyword.FLYING));
    }
}
