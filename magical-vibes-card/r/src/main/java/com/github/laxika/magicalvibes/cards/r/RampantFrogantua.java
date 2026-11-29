package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.PlayersWhoLostGame;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M3C", collectorNumber = "66")
@CardRegistration(set = "M3C", collectorNumber = "118")
public class RampantFrogantua extends Card {

    public RampantFrogantua() {
        addStaticEffect(new DynamicStaticBoostEffect(
                new Scaled(new PlayersWhoLostGame(), 10),
                new Scaled(new PlayersWhoLostGame(), 10),
                Subjects.source()));
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new MayEffect(new MillEffect(new EventValue(), Subjects.you()), "Mill that many cards?"),
                ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.MILL, new CardTypePredicate(CardType.LAND)),
                        Integer.MAX_VALUE, "any number of land cards milled this way"),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .enteringTapped()
                        .underControlOf(Subjects.you()));
    }
}
