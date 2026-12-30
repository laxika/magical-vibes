package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "HOB", collectorNumber = "163")
public class SilvanReveler extends Card {

    public SilvanReveler() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new DrawCardEffect(1),
                new DiscardEffect(1, Subjects.you()),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(
                        StepKind.DISCARD,
                        new CardTypePredicate(CardType.LAND)))
                        .underControlOf(Subjects.you())
                        .enteringTapped());

        addTrigger(new TriggerCondition(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL),
                AbilityZones.GRAVEYARD), TriggerOptions.DEFAULT,
                UnlessPaysEffect.youMayPay("{1}{G}{U}", new PutCardsIntoHandEffect(Subjects.sourceCard()))
                        .withPrompt("Pay {1}{G}{U} to return Silvan Reveler from your graveyard to your hand?"));
    }
}
