package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DSK", collectorNumber = "215")
public class GremlinTamer extends Card {

    public GremlinTamer() {
        CreateTokenEffect gremlin = CreateTokenEffect.creature("Gremlin", 1, 1, CardColor.RED, CardSubtype.GREMLIN);
        addTrigger(List.of(Triggers.enters(Triggers.ENCHANTMENT, ObjectRelation.YOU_CONTROL),
                Triggers.youFullyUnlockRoom()), gremlin);
    }
}
