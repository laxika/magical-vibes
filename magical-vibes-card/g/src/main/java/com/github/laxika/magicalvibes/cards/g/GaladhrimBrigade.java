package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.RepeatedAdditionalCostCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LTC", collectorNumber = "502")
@CardRegistration(set = "LTC", collectorNumber = "546")
public class GaladhrimBrigade extends Card {

    public GaladhrimBrigade() {
        // Squad {1}{G}
        addCastingCost(new RepeatableAdditionalManaCost(List.of("{1}{G}")));

        // Create a token copy of Galadhrim Brigade for each time its squad cost was paid.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenCopyOfTargetPermanentEffect.sourceCopy()
                        .withAmount(new RepeatedAdditionalCostCount("{1}{G}")));

        // Other Elves you control get +1/+1.
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.ELF)));
    }
}
