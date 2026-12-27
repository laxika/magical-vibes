package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TMT", collectorNumber = "119")
@CardRegistration(set = "TMT", collectorNumber = "219")
@CardRegistration(set = "TMT", collectorNumber = "304")
public class MichelangeloImproviser extends Card {

    public MichelangeloImproviser() {
        addSneak("{2}{G}{G}");

        addTrigger(Triggers.dealsCombatDamageToPlayer(), 
                RepeatEffect.addingUp(new Fixed(1), StepKind.CHOOSE, SequenceEffect.of(
                        new MayEffect(ChooseCardEffect.upTo(Subjects.cardsInYourHand(new CardTypePredicate(CardType.CREATURE)), 1,
                                "a creature card from your hand to put onto the battlefield").pickingInHand(), "Put a creature card from your hand onto the battlefield?"),
                        new MayEffect(ChooseCardEffect.upTo(Subjects.except(Subjects.cardsInYourHand(new CardTypePredicate(CardType.LAND)),
                                                Subjects.cardsThisWay(StepKind.CHOOSE)), 1,
                                "a land card from your hand to put onto the battlefield").pickingInHand(), "Put a land card from your hand onto the battlefield?"))),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
