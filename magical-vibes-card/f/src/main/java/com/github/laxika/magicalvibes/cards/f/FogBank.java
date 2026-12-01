package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "M13", collectorNumber = "52")
@CardRegistration(set = "USG", collectorNumber = "75")
@CardRegistration(set = "IMA", collectorNumber = "56")
@CardRegistration(set = "GN3", collectorNumber = "28")
@CardRegistration(set = "C13", collectorNumber = "44")
@CardRegistration(set = "CMD", collectorNumber = "47")
@CardRegistration(set = "C14", collectorNumber = "110")
@CardRegistration(set = "M3C", collectorNumber = "186")
public class FogBank extends Card {

    public FogBank() {
        // "Prevent all combat damage that would be dealt to and dealt by this creature."
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.source()).combatOnly());
        addStaticEffect(PreventDamageToRecipientsEffect.dealtBy(new PermanentIsSourcePermanentPredicate()).combatOnly());
    }
}
