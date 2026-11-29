package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ACR", collectorNumber = "54")
public class EivorWolfKissed extends Card {

    public EivorWolfKissed() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new MillEffect(new EventValue(), Subjects.you()),
                ChooseCardEffect.upToOneOfEach(Subjects.cardsThisWay(StepKind.MILL),
                        new ChooseCardEffect.Each(new CardSubtypePredicate(CardSubtype.SAGA), "a Saga card"),
                        new ChooseCardEffect.Each(new CardTypePredicate(CardType.LAND), "a land card")),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .underControlOf(Subjects.you()));
    }
}
