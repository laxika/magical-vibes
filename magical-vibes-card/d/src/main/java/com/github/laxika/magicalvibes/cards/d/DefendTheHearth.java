package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "THS", collectorNumber = "156")
public class DefendTheHearth extends Card {

    public DefendTheHearth() {
        addSpellEffect(PreventDamageEffect.to(Subjects.eachPlayer()).combatOnly());
    }
}
