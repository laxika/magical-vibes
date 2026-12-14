package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "EMN", collectorNumber = "79")
@CardRegistration(set = "M21", collectorNumber = "82")
@CardRegistration(set = "SLD", collectorNumber = "2158")
public class Unsubstantiate extends Card {

    public Unsubstantiate() {
        addSpellEffect(ReturnToHandEffect.targetSpellOrPermanent(new PermanentIsCreaturePredicate()));
    }
}
