package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

@CardRegistration(set = "MSC", collectorNumber = "599")
public class HyperionSupremeHero extends Card {

    public HyperionSupremeHero() {
        addStaticEffect(PreventDamageToRecipientsEffect.toYouAnd(Subjects.controlledBy(Subjects.you(),
                new PermanentHasSubtypePredicate(CardSubtype.HERO))).preventingAllBut(1));
    }
}
