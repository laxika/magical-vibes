package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "KLD", collectorNumber = "27")
@CardRegistration(set = "KLR", collectorNumber = "30")
public class ServoExhibition extends Card {

    public ServoExhibition() {
        addSpellEffect(CreateTokenEffect.colorlessCreature("Servo", 1, 1, CardSubtype.SERVO).withAmount(2)
                .withTypes(CardType.ARTIFACT));
    }
}
