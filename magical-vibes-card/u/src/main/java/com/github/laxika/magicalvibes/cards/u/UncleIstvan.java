package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "4ED", collectorNumber = "165")
@CardRegistration(set = "DRK", collectorNumber = "54")
@CardRegistration(set = "TSB", collectorNumber = "51")
public class UncleIstvan extends Card {

    public UncleIstvan() {
        // "Prevent all damage that would be dealt to this creature by creatures."
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.source()).from(new PermanentIsCreaturePredicate()));
    }
}
