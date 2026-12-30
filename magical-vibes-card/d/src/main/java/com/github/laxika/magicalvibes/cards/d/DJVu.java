package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "POR", collectorNumber = "53")
@CardRegistration(set = "P02", collectorNumber = "36")
public class DJVu extends Card {

    public DJVu() {
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.SORCERY)));
    }
}
