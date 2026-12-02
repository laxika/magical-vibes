package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "ONS", collectorNumber = "269")
public class KamahlsSummons extends Card {

    public KamahlsSummons() {
        var creature = new CardTypePredicate(CardType.CREATURE);
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.eachPlayer(), creature),
                Integer.MAX_VALUE, "creature cards to reveal").eachChooses(Subjects.eachPlayer()));
        addSpellEffect(RevealCardsFromHandEffect.cards(Subjects.eachPlayer(), Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new CreateTokenEffect("Bear", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR),
                Set.of(), Set.of())
                .withAmount(AmountThisWay.revealedCards(creature).controlledByYou())
                .forController(Subjects.eachPlayer()));
    }
}
