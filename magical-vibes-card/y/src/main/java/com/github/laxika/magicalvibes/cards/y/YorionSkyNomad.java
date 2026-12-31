package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.FlickerEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "IKO", collectorNumber = "232")
@CardRegistration(set = "MUL", collectorNumber = "64")
@CardRegistration(set = "MUL", collectorNumber = "129")
@CardRegistration(set = "MUL", collectorNumber = "194")
@CardRegistration(set = "MB2", collectorNumber = "94")
public class YorionSkyNomad extends Card {

    public YorionSkyNomad() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                FlickerEffect.exileControllersAnyNumberPermanentsReturnAtStep(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentNotPredicate(new PermanentIsLandPredicate()),
                                new PermanentOwnedBySourceControllerPredicate(),
                                new PermanentControlledBySourceControllerPredicate(),
                                new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate()))),
                        "other nonland permanents you own and control", TurnStep.END_STEP, false));
    }
}
