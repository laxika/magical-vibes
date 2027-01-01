package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "FDN", collectorNumber = "45")
@CardRegistration(set = "FDN", collectorNumber = "309")
@CardRegistration(set = "FDN", collectorNumber = "377")
@CardRegistration(set = "FDN", collectorNumber = "455")
public class KioraTheRisingTide extends Card {

    public KioraTheRisingTide() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                new DrawCardEffect(2),
                new DiscardEffect(2, Subjects.you())));

        addTrigger(Triggers.attacks(),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.cardsInGraveyardAtLeast(7)),
                new MayEffect(CreateTokenEffect.creature("Scion of the Deep", 8, 8, CardColor.BLUE, CardSubtype.OCTOPUS)
                        .legendary(),
                        "Create Scion of the Deep?"));
    }
}
