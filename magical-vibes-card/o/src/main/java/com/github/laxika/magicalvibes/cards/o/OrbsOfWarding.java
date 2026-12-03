package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantControllerKeywordEffect;

@CardRegistration(set = "ORI", collectorNumber = "234")
public class OrbsOfWarding extends Card {

    public OrbsOfWarding() {
        // "You have hexproof."
        addStaticEffect(new GrantControllerKeywordEffect(Keyword.HEXPROOF));
        // "If a creature would deal damage to you, prevent 1 of that damage."
        addStaticEffect(PreventDamageToRecipientsEffect.toYou().from(new PermanentIsCreaturePredicate()).preventing(1));
    }
}
