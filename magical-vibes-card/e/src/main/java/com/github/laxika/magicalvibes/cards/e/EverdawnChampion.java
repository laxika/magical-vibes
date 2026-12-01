package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "RIX", collectorNumber = "6")
@CardRegistration(set = "GNT", collectorNumber = "11")
public class EverdawnChampion extends Card {

    public EverdawnChampion() {
        // "Prevent all combat damage that would be dealt to this creature."
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.source()).combatOnly());
    }
}
