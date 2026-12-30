package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

@CardRegistration(set = "LRW", collectorNumber = "101")
public class BoggartBirthRite extends Card {

    public BoggartBirthRite() {
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardSubtypePredicate(CardSubtype.GOBLIN)));
    }
}
