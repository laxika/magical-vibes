package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SuspectEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MKM", collectorNumber = "139")
public class PersonOfInterest extends Card {

    public PersonOfInterest() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new SuspectEffect(Subjects.source()),
                CreateTokenEffect.creature("Detective", 2, 2, List.of(CardColor.WHITE, CardColor.BLUE),
                        CardSubtype.DETECTIVE));
    }
}
