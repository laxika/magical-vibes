package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "OGW", collectorNumber = "83")
@CardRegistration(set = "IKO", collectorNumber = "81")
public class CorpseChurn extends Card {

    public CorpseChurn() {
        addSpellEffect(SequenceEffect.of(
                new MillEffect(3, Subjects.you()),
                PutCardsIntoHandEffect.upToFromYourGraveyard(
                        new Fixed(1),
                        new CardTypePredicate(CardType.CREATURE),
                        "a creature card")));
    }
}
