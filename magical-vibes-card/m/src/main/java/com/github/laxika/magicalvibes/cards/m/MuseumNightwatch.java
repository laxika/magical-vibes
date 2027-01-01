package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MKM", collectorNumber = "25")
public class MuseumNightwatch extends Card {

    public MuseumNightwatch() {
        addMorph("{1}{W}");
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Detective", 2, 2, List.of(CardColor.WHITE, CardColor.BLUE),
                        CardSubtype.DETECTIVE));
    }
}
