package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "JUD", collectorNumber = "83")
@CardRegistration(set = "VMA", collectorNumber = "152")
public class BurningWish extends Card {

    public BurningWish() {
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsOutsideTheGame(Subjects.you(), new CardTypePredicate(CardType.SORCERY)), 1,
                "a sorcery card you own from outside the game").revealing());
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new ExileSpellEffect());
    }
}
