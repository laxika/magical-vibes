package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "HOB", collectorNumber = "114")
@CardRegistration(set = "HOC", collectorNumber = "114")
public class ThorinMountainKing extends Card {

    public ThorinMountainKing() {
        setAllowSharedTargets(true);
        AttachSourceEquipmentToTargetCreatureEffect attach =
                new AttachSourceEquipmentToTargetCreatureEffect(Subjects.target(1), Subjects.target(0));
        // The reflexive ability's "up to one target creature" is its own target, chosen as it goes on the stack.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                attach,
                new ConditionalEffect(new HappenedThisWay(StepKind.ATTACH),
                        QueueReflexiveAbilityEffect.eachAbout(
                                SequenceEffect.upToOneTarget(DealDamageEffect.toTargetCreature(new SourcePower())
                                        .byTriggeringPermanent()),
                                Subjects.target(0))));
        target(TargetFilters.creatureYouControl()).bindEffect(attach);
        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT),
                "Target must be an Equipment you control"), 0, 99);
    }
}
