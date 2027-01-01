package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "AVR", collectorNumber = "40")
@CardRegistration(set = "DDQ", collectorNumber = "23")
public class VoiceOfTheProvinces extends Card {

    public VoiceOfTheProvinces() {
        // When this creature enters, create a 1/1 white Human creature token.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Human", 1, 1, CardColor.WHITE, CardSubtype.HUMAN));
    }
}
