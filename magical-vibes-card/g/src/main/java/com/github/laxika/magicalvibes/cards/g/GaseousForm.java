package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "TMP", collectorNumber = "65")
@CardRegistration(set = "EMA", collectorNumber = "51")
@CardRegistration(set = "TPR", collectorNumber = "51")
@CardRegistration(set = "6ED", collectorNumber = "71")
@CardRegistration(set = "5ED", collectorNumber = "90")
@CardRegistration(set = "4ED", collectorNumber = "74")
@CardRegistration(set = "BTD", collectorNumber = "8")
@CardRegistration(set = "LEG", collectorNumber = "59")
public class GaseousForm extends Card {

    public GaseousForm() {
        target(TargetFilters.creature())
                .addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.attachedCreature()).combatOnly())
                .addStaticEffect(PreventDamageToRecipientsEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate()).combatOnly());
    }
}
