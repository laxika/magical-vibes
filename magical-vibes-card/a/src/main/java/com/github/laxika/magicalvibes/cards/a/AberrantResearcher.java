package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.p.PerfectedForm;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "INR", collectorNumber = "52")
@CardRegistration(set = "INR", collectorNumber = "454")
@CardRegistration(set = "SOI", collectorNumber = "49")
public class AberrantResearcher extends Card {

    public AberrantResearcher() {
        setBackFaceCard(new PerfectedForm());

        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new MillEffect(1, Subjects.you()),
                new ConditionalEffect(HappenedThisWay.toACard(StepKind.MILL, CardPredicateUtils.instantOrSorcery()),
                        new TransformSelfEffect()));
    }

    @Override
    public String getBackFaceClassName() {
        return "PerfectedForm";
    }
}
