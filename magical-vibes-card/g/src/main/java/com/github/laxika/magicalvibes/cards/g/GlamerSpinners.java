package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SHM", collectorNumber = "141")
public class GlamerSpinners extends Card {

    public GlamerSpinners() {
        // When this creature enters, attach all Auras enchanting target permanent to another permanent with the same
        // controller. Only the permanent losing its Auras is targeted; the one receiving them is chosen as the ability
        // resolves among those every one of the Auras could enchant, and with none they don't move (rulings).
        PermanentSubject auras = Subjects.attachmentsOf(Subjects.target(),
                new PermanentHasSubtypePredicate(CardSubtype.AURA));
        target(TargetFilters.permanent()).addTrigger(Triggers.enters(ObjectRelation.THIS),
                DeclareTargetEffect.of(TargetPredicates.permanent()),
                ChoosePermanentsEffect.exactly(1,
                                Subjects.except(
                                        Subjects.controlledBy(
                                                Subjects.controllerOf(Subjects.targetDeclaredElsewhere()),
                                                new PermanentTruePredicate()),
                                        Subjects.targetDeclaredElsewhere()),
                                "another permanent with the same controller")
                        .thatCanHost(auras),
                new AttachSourceEquipmentToTargetCreatureEffect(auras, Subjects.thisWay(StepKind.CHOOSE)));
    }
}
