package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "LCI", collectorNumber = "90")
public class AnotherChance extends Card {

    public AnotherChance() {
        addSpellEffect(new MayEffect(new MillEffect(2, Subjects.you()), "Mill two cards?"));
        addSpellEffect(PutCardsIntoHandEffect.upToFromYourGraveyard(new Fixed(2),
                new CardTypePredicate(CardType.CREATURE),
                "creature cards"));
    }
}
