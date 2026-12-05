package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LRW", collectorNumber = "131")
public class NettlevineBlight extends Card {

    public NettlevineBlight() {
        PermanentPredicate creatureOrLand = new PermanentAnyOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentIsLandPredicate()));
        target(new PermanentPredicateTargetFilter(creatureOrLand, "Target must be a creature or land"))
                // Enchanted permanent has "At the beginning of your end step, sacrifice this permanent
                // and attach Nettlevine Blight to a creature or land you control."
                .addStaticEffect(new GrantTriggeredAbilityEffect(new TriggeredAbility(
                        Triggers.endStep(ActivePlayer.YOU),
                        SequenceEffect.of(
                                new SacrificeSelfEffect(Subjects.source()),
                                ChoosePermanentsEffect.exactly(1,
                                                Subjects.controlledBy(Subjects.you(), creatureOrLand),
                                                "a creature or land you control")
                                        .thatCanHost(Subjects.granter()),
                                new AttachSourceEquipmentToTargetCreatureEffect(Subjects.granter(),
                                        Subjects.thisWay(StepKind.CHOOSE)))),
                        Subjects.attached()));
    }
}
