package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.IntuitionEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "128")
public class EcologicalAppreciation extends Card {

    public EcologicalAppreciation() {
        addSpellEffect(IntuitionEffect.upToDifferentlyNamed(4, new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardManaValueAtMostAmountPredicate(new XValue())))).andGraveyard());
        addSpellEffect(new ConditionalEffect(new HappenedThisWay(StepKind.REVEAL), ChoosePlayerEffect.opponent()));
        addSpellEffect(ChooseCardEffect.exactly(Subjects.revealedThisWay(), 2,
                "two of the revealed cards to shuffle into the library")
                .by(Subjects.playersThisWay(StepKind.CHOOSE)));
        addSpellEffect(PutCardsIntoLibraryEffect.shuffledIn(Subjects.cardsThisWay(StepKind.CHOOSE))
                .alwaysShuffling(Subjects.you()));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.except(Subjects.revealedThisWay(), Subjects.cardsThisWay(StepKind.CHOOSE))));
        addSpellEffect(new ExileSpellEffect());
    }
}
