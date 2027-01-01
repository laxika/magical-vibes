package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "ROE", collectorNumber = "183")
@CardRegistration(set = "2XM", collectorNumber = "169")
public class GelatinousGenesis extends Card {

    public GelatinousGenesis() {
        addSpellEffect(CreateTokenEffect.creature("Ooze", new XValue(), CardColor.GREEN, CardSubtype.OOZE)
                .withAmount(new XValue()));
    }
}
