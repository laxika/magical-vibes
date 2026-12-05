package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.EnchantedPermanentMatches;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AdditionalCombatPhaseEffect;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "RAV", collectorNumber = "116")
@CardRegistration(set = "SLD", collectorNumber = "2347")
@CardRegistration(set = "C16", collectorNumber = "121")
public class BreathOfFury extends Card {

    public BreathOfFury() {
        target(TargetFilters.creatureYouControl());
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                SequenceEffect.of(
                        new SacrificeSelfEffect(Subjects.attachedAtTrigger()),
                        ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(), "a creature you control")
                                .thatCanHost(Subjects.source()),
                        new AttachSourceEquipmentToTargetCreatureEffect(Subjects.source(),
                                Subjects.thisWay(StepKind.CHOOSE)),
                        new ConditionalEffect(
                                new AllOf(List.of(
                                        HappenedThisWay.sacrificed(),
                                        new EnchantedPermanentMatches(new PermanentIsCreaturePredicate(),
                                                "Breath of Fury is attached to a creature"))),
                                SequenceEffect.of(
                                        new UntapPermanentsEffect(Subjects.controlledBy(Subjects.you(),
                                                new PermanentIsCreaturePredicate())),
                                        new AdditionalCombatPhaseEffect(1)))));
    }
}
