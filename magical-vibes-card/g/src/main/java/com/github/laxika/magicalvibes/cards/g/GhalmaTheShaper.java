package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ConjureCardNamedIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "YONE", collectorNumber = "1")
public class GhalmaTheShaper extends Card {

    public GhalmaTheShaper() {
        addTrigger(Triggers.attacks(),
                new ConjureCardNamedIntoHandEffect("SOM", "24", false),
                CreateTokenEffect.colorlessCreature("Myr", 1, 1, CardSubtype.MYR).withTypes(CardType.ARTIFACT));
    }
}
