package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;

@CardRegistration(set = "MRD", collectorNumber = "26")
public class SphereOfPurity extends Card {

    public SphereOfPurity() {
        // "If an artifact would deal damage to you, prevent 1 of that damage."
        addStaticEffect(PreventDamageToRecipientsEffect.toYou().from(new PermanentIsArtifactPredicate()).preventing(1));
    }
}
