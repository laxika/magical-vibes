package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;


@CardRegistration(set = "PC2", collectorNumber = "24")
@CardRegistration(set = "PCA", collectorNumber = "24")
@CardRegistration(set = "SLD", collectorNumber = "2355")
@CardRegistration(set = "SLD", collectorNumber = "2359")
public class SakashimasStudent extends Card {

    public SakashimasStudent() {
        addNinjutsu("{1}{U}");

        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .except(CopyExceptions.withSubtypes(CardSubtype.NINJA)));
    }
}
