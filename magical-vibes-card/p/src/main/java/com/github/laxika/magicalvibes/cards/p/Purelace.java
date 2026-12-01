package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "4ED", collectorNumber = "43")
@CardRegistration(set = "SUM", collectorNumber = "32")
@CardRegistration(set = "LEA", collectorNumber = "32")
@CardRegistration(set = "3ED", collectorNumber = "32")
@CardRegistration(set = "2ED", collectorNumber = "33")
@CardRegistration(set = "LEB", collectorNumber = "33")
public class Purelace extends Card {

    public Purelace() {
        addSpellEffect(BecomeColorsEffect.of(CardColor.WHITE, Subjects.target(), Duration.PERMANENT).orTargetSpell());
    }
}
