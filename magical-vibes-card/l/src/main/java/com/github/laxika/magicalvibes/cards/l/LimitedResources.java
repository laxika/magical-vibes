package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersCantPlayLandsIfPermanentCountEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "EXO", collectorNumber = "10")
public class LimitedResources extends Card {

    public LimitedResources() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 5, Subjects.allLands(), "five lands"),
                new SacrificeSelfEffect(
                        Subjects.except(Subjects.allLands(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
        addStaticEffect(new PlayersCantPlayLandsIfPermanentCountEffect(10, new PermanentIsLandPredicate()));
    }
}
