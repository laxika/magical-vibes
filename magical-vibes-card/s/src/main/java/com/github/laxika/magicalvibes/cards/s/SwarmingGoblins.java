package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "AFR", collectorNumber = "162")
public class SwarmingGoblins extends Card {

    public SwarmingGoblins() {
        CreateTokenEffect goblin = CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN);
        addTrigger(Triggers.enters(ObjectRelation.THIS), new RollD20Effect(
                goblin,
                goblin.withAmount(2),
                goblin.withAmount(3)));
    }
}
