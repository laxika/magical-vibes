package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MRD", collectorNumber = "239")
public class ScytheOfTheWretched extends Card {

    public ScytheOfTheWretched() {
        addStaticEffect(new StaticBoostEffect(2, 2, Subjects.attachedCreature()));
        addTrigger(Triggers.creatureDies(ObjectRelation.DAMAGED_BY_ATTACHED),
                SequenceEffect.of(
                        new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()).underControlOf(Subjects.you()),
                        new AttachSourceEquipmentToTargetCreatureEffect(Subjects.source(),
                                Subjects.returnedThisResolution())));
        addActivatedAbility(new EquipActivatedAbility("{4}"));
    }
}
