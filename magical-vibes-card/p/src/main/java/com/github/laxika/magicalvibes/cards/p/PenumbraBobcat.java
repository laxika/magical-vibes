package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "APC", collectorNumber = "82")
@CardRegistration(set = "DMR", collectorNumber = "172")
public class PenumbraBobcat extends Card {

    public PenumbraBobcat() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Cat", 2, 1, CardColor.BLACK, CardSubtype.CAT));
    }
}
