package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "FIN", collectorNumber = "18")
public class DwarvenCastleGuard extends Card {

    public DwarvenCastleGuard() {
        // When this creature dies, create a 1/1 colorless Hero creature token.
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Hero", 1, 1, CardSubtype.HERO));
    }
}
