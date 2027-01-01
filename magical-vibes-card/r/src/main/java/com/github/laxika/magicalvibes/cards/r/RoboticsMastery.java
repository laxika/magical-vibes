package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "SPM", collectorNumber = "41")
@CardRegistration(set = "OM1", collectorNumber = "41")
@CardRegistration(set = "MSC", collectorNumber = "786")
public class RoboticsMastery extends Card {

    public RoboticsMastery() {
        target(TargetFilters.creature())
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        CreateTokenEffect.colorlessCreature("Robot", 1, 1, CardSubtype.ROBOT).withAmount(2)
                                .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING))
                .addStaticEffect(new StaticBoostEffect(2, 2, Subjects.attachedCreature()));
    }
}
