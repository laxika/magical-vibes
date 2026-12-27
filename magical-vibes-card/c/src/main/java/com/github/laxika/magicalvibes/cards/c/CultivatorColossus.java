package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "INR", collectorNumber = "190")
@CardRegistration(set = "INR", collectorNumber = "317")
@CardRegistration(set = "INR", collectorNumber = "409")
@CardRegistration(set = "VOW", collectorNumber = "195")
@CardRegistration(set = "DBL", collectorNumber = "462")
public class CultivatorColossus extends Card {

    public CultivatorColossus() {
        // Cultivator Colossus's power and toughness are each equal to the number of lands you control.
        PermanentCount landsYouControl =
                new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER);
        addStaticEffect(new SetPowerToughnessToAmountEffect(landsYouControl, landsYouControl));

        // When this creature enters, you may put a land card from your hand onto the battlefield tapped.
        // If you do, draw a card and repeat this process.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                RepeatEffect.untilNoOne(StepKind.RETURN, SequenceEffect.of(
                        PutCardsOntoBattlefieldEffect.fromYourHandTapped(
                                new CardTypePredicate(CardType.LAND), "a land card"),
                        new ConditionalEffect(HappenedThisWay.returned(), new DrawCardEffect()))));
    }
}
