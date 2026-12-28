package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRF", collectorNumber = "142")
@CardRegistration(set = "DSC", collectorNumber = "200")
@CardRegistration(set = "MKC", collectorNumber = "187")
public class TemurWarShaman extends Card {

    public TemurWarShaman() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                PutCardsOntoBattlefieldEffect.topCardOfYourLibrary().manifested());
        target(TargetFilters.creatureAnOpponentControls())
                .addTrigger(Triggers.turnedFaceUp(Triggers.CREATURE, ObjectRelation.YOU_CONTROL),
                        new MayEffect(
                                FightEffect.fightsTarget(Subjects.triggeringOrSource()),
                                "Have it fight target creature you don't control?"));
    }
}
