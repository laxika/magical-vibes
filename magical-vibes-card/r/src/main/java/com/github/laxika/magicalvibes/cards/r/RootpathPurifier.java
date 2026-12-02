package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.GrantSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "BRC", collectorNumber = "24")
@CardRegistration(set = "BRC", collectorNumber = "44")
public class RootpathPurifier extends Card {

    public RootpathPurifier() {
        addStaticEffect(new GrantSupertypeEffect(CardSupertype.BASIC, Subjects.landsYouControl(), null,
                Subjects.cardsInYourLibrary(new CardTypePredicate(CardType.LAND))));
    }
}
