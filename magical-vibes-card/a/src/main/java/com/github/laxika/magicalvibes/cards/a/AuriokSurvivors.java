package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NPH", collectorNumber = "3")
public class AuriokSurvivors extends Card {

    public AuriokSurvivors() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                SequenceEffect.of(
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardSubtypePredicate(CardSubtype.EQUIPMENT)),
                        new ConditionalEffect(HappenedThisWay.returned(), new MayEffect(
                                new AttachSourceEquipmentToTargetCreatureEffect(Subjects.returned(), Subjects.source()),
                                "Attach it to this creature?"))),
                "Return an Equipment card from your graveyard to the battlefield?"
        ));
    }
}
