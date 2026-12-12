package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedEventTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "SPM", collectorNumber = "37")
@CardRegistration(set = "SPM", collectorNumber = "253")
@CardRegistration(set = "OM1", collectorNumber = "48")
public class MysterioMasterOfIllusion extends Card {

    public MysterioMasterOfIllusion() {
        CreateTokenEffect illusionVillain = new CreateTokenEffect(
                new PermanentCount(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentHasSubtypePredicate(CardSubtype.VILLAIN),
                                new PermanentNotPredicate(new PermanentIsTokenPredicate()))),
                        CountScope.CONTROLLER),
                "Illusion Villain", 3, 3, CardColor.BLUE,
                List.of(CardSubtype.ILLUSION, CardSubtype.VILLAIN), Set.of(), Set.of());
        addTrigger(Triggers.enters(ObjectRelation.THIS), illusionVillain,
                RegisterDelayedEventTriggerEffect.aboutWhenSourceLeaves(Subjects.createdThisResolution(),
                        new ExileTargetPermanentEffect(Subjects.triggeringAll())));
    }
}
