package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FDN", collectorNumber = "64")
public class InfestationSage extends Card {

    public InfestationSage() {
        // When this creature dies, create a 1/1 black and green Insect creature token with flying.
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Insect", 1, 1, List.of(CardColor.BLACK, CardColor.GREEN),
                        CardSubtype.INSECT)
                        .withKeywords(Keyword.FLYING));
    }
}
