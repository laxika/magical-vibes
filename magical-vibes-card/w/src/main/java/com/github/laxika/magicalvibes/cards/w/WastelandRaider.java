package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.RepeatedAdditionalCostCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "PIP", collectorNumber = "52")
@CardRegistration(set = "PIP", collectorNumber = "911")
@CardRegistration(set = "PIP", collectorNumber = "383")
@CardRegistration(set = "PIP", collectorNumber = "580")
public class WastelandRaider extends Card {

    public WastelandRaider() {
        addCastingCost(new RepeatableAdditionalManaCost(List.of("{2}")));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.eachPlayer()));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenCopyOfTargetPermanentEffect.sourceCopy().withAmount(new RepeatedAdditionalCostCount("{2}")));
    }
}
