package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;

@CardRegistration(set = "YSNC", collectorNumber = "13")
public class GiantRegrowth extends Card {

    public GiantRegrowth() {
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(null));
        addSpellEffect(PerpetuallyBoostCardEffect.toCards(
                Subjects.cardsThisWay(StepKind.RETURN, new CardTypePredicate(CardType.CREATURE)), 3, 3));
    }
}
