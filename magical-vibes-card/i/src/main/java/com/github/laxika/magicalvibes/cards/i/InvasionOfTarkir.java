package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.d.DefiantThundermaw;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;

@CardRegistration(set = "MOM", collectorNumber = "149")
public class InvasionOfTarkir extends Card {

    public InvasionOfTarkir() {
        setBackFaceCard(new DefiantThundermaw());

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChooseCardEffect.upTo(Subjects.cardsInYourHand(new CardSubtypePredicate(CardSubtype.DRAGON)),
                        Integer.MAX_VALUE, "Dragon cards to reveal from your hand"),
                RevealCardsFromHandEffect.cards(Subjects.you(), Subjects.cardsThisWay(StepKind.CHOOSE)),
                QueueReflexiveAbilityEffect.withEventValue(
                        DealDamageEffect.toAnyOtherTarget(new Sum(new Fixed(2), new EventValue())),
                        new AmountThisWay(StepKind.REVEAL)));
    }

    @Override
    public String getBackFaceClassName() {
        return "DefiantThundermaw";
    }
}
