package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "SOS", collectorNumber = "203")
public class MindRoots extends Card {

    public MindRoots() {
        addSpellEffect(new DiscardEffect(2, Subjects.targetPlayer()));
        addSpellEffect(ChooseCardEffect.upTo(
                Subjects.cardsThisWay(StepKind.DISCARD, new CardTypePredicate(CardType.LAND)), 1,
                "a land card discarded this way"));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE), true)
                .underControlOf(Subjects.you()));
    }
}
