package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject.OtherPermanentsSharing.SharedQuality;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OHOP", collectorNumber = "18")
@CardRegistration(set = "OPCA", collectorNumber = "39")
@CardRegistration(set = "MOC", collectorNumber = "147")
public class IsleOfVesuva extends Card {

    public IsleOfVesuva() {
        addTrigger(Triggers.enters(
                        new PermanentAllOfPredicate(List.of(
                                Triggers.CREATURE,
                                new PermanentNotPredicate(new PermanentIsTokenPredicate()))),
                        ObjectRelation.ANOTHER),
                CreateTokenCopyOfTargetPermanentEffect.ofTriggeringPermanent()
                        .forController(Subjects.controllerOf(Subjects.triggering())));
        target(TargetFilters.creature()).addTrigger(Triggers.chaosEnsues(),
                new DestroyTargetPermanentEffect(Subjects.allOf(Subjects.target(),
                        Subjects.otherCreaturesSharing(Subjects.target(), SharedQuality.NAME))));
    }
}
