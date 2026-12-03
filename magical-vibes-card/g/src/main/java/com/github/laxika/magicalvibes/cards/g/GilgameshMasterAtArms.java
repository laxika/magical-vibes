package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.LibrarySelectionFollowUp;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIN", collectorNumber = "139")
@CardRegistration(set = "FIN", collectorNumber = "338")
@CardRegistration(set = "FIN", collectorNumber = "461")
public class GilgameshMasterAtArms extends Card {

    public GilgameshMasterAtArms() {
        PermanentSubject putEquipment = Subjects.picked(new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT));
        LookAtTopCardsEffect search =
                LookAtTopCardsEffect.mayPutAnyNumberMatchingOntoBattlefieldRestOnBottomRandom(
                        6,
                        new CardSubtypePredicate(CardSubtype.EQUIPMENT),
                        LibrarySelectionFollowUp.reflexive(SequenceEffect.of(
                                ChoosePermanentsEffect.exactly(1,
                                                Subjects.controlledBy(Subjects.you(),
                                                        new PermanentHasSubtypePredicate(CardSubtype.SAMURAI)),
                                                "a Samurai you control")
                                        .thatCanHostOneOf(putEquipment)
                                        .keptApart(),
                                ChoosePermanentsEffect.exactly(1, putEquipment, "one of those Equipment")
                                        .thatCanBeAttachedTo(Subjects.thisWay(StepKind.CHOOSE_APART)),
                                new AttachSourceEquipmentToTargetCreatureEffect(
                                        Subjects.thisWay(StepKind.CHOOSE), Subjects.thisWay(StepKind.CHOOSE_APART))),
                                "Attach one of those Equipment to a Samurai you control?"));
        addTrigger(Triggers.enters(ObjectRelation.THIS), search);
        addTrigger(Triggers.attacks(), search);
    }
}
