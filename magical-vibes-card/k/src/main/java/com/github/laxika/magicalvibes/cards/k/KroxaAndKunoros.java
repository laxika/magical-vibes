package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOM", collectorNumber = "245")
@CardRegistration(set = "MOM", collectorNumber = "312")
public class KroxaAndKunoros extends Card {

    public KroxaAndKunoros() {
        PutCardsOntoBattlefieldEffect returnCreature = PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(
                new CardTypePredicate(CardType.CREATURE));

        MayEffect exileFive = new MayEffect(
                SequenceEffect.of(
                        ExileCardsEffect.fromOwnGraveyard(5, null),
                        new ConditionalEffect(HappenedThisWay.atLeast(StepKind.EXILE, 5),
                                new QueueReflexiveAbilityEffect(returnCreature))),
                "Exile five cards from your graveyard?");
        addTrigger(Triggers.enters(ObjectRelation.THIS), exileFive);
        addTrigger(Triggers.attacks(), exileFive);
    }
}
