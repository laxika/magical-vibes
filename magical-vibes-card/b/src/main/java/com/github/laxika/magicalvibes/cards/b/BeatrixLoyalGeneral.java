package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIN", collectorNumber = "426")
@CardRegistration(set = "FIN", collectorNumber = "554")
public class BeatrixLoyalGeneral extends Card {

    public BeatrixLoyalGeneral() {
        target(TargetFilters.creatureYouControl())
                .addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                        new MayEffect(
                                SequenceEffect.of(
                                        ChoosePermanentsEffect.anyNumber(Subjects.controlledBy(Subjects.you(),
                                                                new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)),
                                                        "any number of Equipment you control")
                                                .thatCanBeAttachedTo(Subjects.targetDeclaredElsewhere()),
                                        new AttachSourceEquipmentToTargetCreatureEffect(
                                                Subjects.thisWay(StepKind.CHOOSE), Subjects.target())),
                                "Attach any number of Equipment you control to target creature you control?"));
    }
}
