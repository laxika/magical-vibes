package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "M11", collectorNumber = "182")
public class HuntersFeast extends Card {

    public HuntersFeast() {
        target(0, 99).addSpellEffect(new GainLifeEffect(6, Subjects.targetPlayer()));
    }
}
