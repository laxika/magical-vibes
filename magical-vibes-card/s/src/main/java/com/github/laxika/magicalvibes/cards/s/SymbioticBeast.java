package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ONS", collectorNumber = "287")
@CardRegistration(set = "DMR", collectorNumber = "180")
public class SymbioticBeast extends Card {

    public SymbioticBeast() {
        // When this creature dies, create four 1/1 green Insect creature tokens.
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Insect", 1, 1, CardColor.GREEN, CardSubtype.INSECT).withAmount(4));
    }
}
