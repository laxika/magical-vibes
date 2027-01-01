package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import com.github.laxika.magicalvibes.model.effect.EchoEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "UDS", collectorNumber = "85")
public class GoblinMarshal extends Card {

    public GoblinMarshal() {
        // When this creature enters or dies, create two 1/1 red Goblin creature tokens.
        CreateTokenEffect goblinTokens = CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN)
                .withAmount(2);
        addTrigger(Triggers.enters(ObjectRelation.THIS), goblinTokens);
        addTrigger(Triggers.dies(ObjectRelation.THIS), goblinTokens);

        // Echo {4}{R}{R}.
        addStaticEffect(new EchoEffect("{4}{R}{R}"));
    }
}
