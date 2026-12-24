package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "EVE", collectorNumber = "5")
public class Endure extends Card {

    public Endure() {
        addSpellEffect(PreventDamageEffect.toYouAnd(Subjects.permanentsYouControl()));
    }
}
