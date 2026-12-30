package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FUT", collectorNumber = "165")
@CardRegistration(set = "2XM", collectorNumber = "299")
@CardRegistration(set = "BRR", collectorNumber = "59")
@CardRegistration(set = "MB2", collectorNumber = "98")
public class SwordOfTheMeek extends Card {

    public SwordOfTheMeek() {
        addStaticEffect(new StaticBoostEffect(1, 2, Subjects.attachedCreature()));
        addActivatedAbility(new EquipActivatedAbility("{2}"));
        addTrigger(new TriggerCondition(Triggers.enters(
                                new PermanentAllOfPredicate(List.of(
                                        Triggers.CREATURE,
                                        new PermanentAllOfPredicate(List.of(
                                                new PermanentIsCreaturePredicate(),
                                                new PermanentPowerAtLeastPredicate(1),
                                                new PermanentPowerAtMostPredicate(1),
                                                new PermanentToughnessAtLeastPredicate(1),
                                                new PermanentToughnessAtMostPredicate(1))))),
                                ObjectRelation.YOU_CONTROL),
                        AbilityZones.GRAVEYARD),
                TriggerOptions.DEFAULT,
                new MayEffect(SequenceEffect.of(
                        new PutCardsOntoBattlefieldEffect(Subjects.sourceCard()).underControlOf(Subjects.you()),
                        new AttachSourceEquipmentToTargetCreatureEffect(Subjects.returnedThisResolution(), Subjects.triggering())),
                        "Return this card from your graveyard to the battlefield, then attach it to that creature?"));
    }
}
