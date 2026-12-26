package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MH2", collectorNumber = "43")
public class FoulWatcher extends Card {

    public FoulWatcher() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new SurveilEffect(1));
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(), new StaticBoostEffect(1, 0, Subjects.source())));
    }
}
