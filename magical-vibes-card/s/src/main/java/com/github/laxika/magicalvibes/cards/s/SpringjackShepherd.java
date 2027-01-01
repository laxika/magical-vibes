package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.ColorManaSymbolsAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "EVE", collectorNumber = "15")
public class SpringjackShepherd extends Card {

    public SpringjackShepherd() {
        // Chroma — When this creature enters, create a 0/1 white Goat creature token for each
        // white mana symbol in the mana costs of permanents you control.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Goat", 0, 1, CardColor.WHITE, CardSubtype.GOAT)
                        .withAmount(new ColorManaSymbolsAmongControlledPermanents(ManaColor.WHITE)));
    }
}
