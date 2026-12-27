package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "MOM", collectorNumber = "128")
public class UnsealTheNecropolis extends Card {

    public UnsealTheNecropolis() {
        addSpellEffect(new MillEffect(3, Subjects.eachPlayer()));
        addSpellEffect(PutCardsIntoHandEffect.upToFromYourGraveyard(new Fixed(2),
                new CardTypePredicate(CardType.CREATURE),
                "creature cards"));
    }
}
