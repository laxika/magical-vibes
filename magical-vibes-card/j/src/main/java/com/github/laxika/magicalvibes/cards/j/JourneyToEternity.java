package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.a.AtzalCaveOfEternity;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "RIX", collectorNumber = "160")
public class JourneyToEternity extends Card {

    public JourneyToEternity() {
        setBackFaceCard(new AtzalCaveOfEternity());

        target(TargetFilters.creatureYouControl())
                .addTrigger(Triggers.dies(ObjectRelation.ENCHANTED),
                        SequenceEffect.of(new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()).underControlOf(Subjects.you()),
                                new PutCardsOntoBattlefieldEffect(Subjects.sourceCard()).underControlOf(Subjects.you()).enteringTransformed()));
    }

    @Override
    public String getBackFaceClassName() {
        return "AtzalCaveOfEternity";
    }
}
