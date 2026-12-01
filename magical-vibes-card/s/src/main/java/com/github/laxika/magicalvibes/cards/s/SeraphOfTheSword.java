package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "M14", collectorNumber = "31")
@CardRegistration(set = "FDC", collectorNumber = "48")
public class SeraphOfTheSword extends Card {

    public SeraphOfTheSword() {
        // "Prevent all combat damage that would be dealt to this creature."
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.source()).combatOnly());
    }
}
