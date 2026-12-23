package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyChangeCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YWOE", collectorNumber = "5")
public class TalionsThroneguard extends Card {

    public TalionsThroneguard() {
        addStaticEffect(KickerEffect.bargain());
        target(0, 1).addTrigger(Triggers.enters(ObjectRelation.THIS),
                ReturnToHandEffect.targetSpellOrPermanent(new PermanentNotPredicate(new PermanentIsLandPredicate())),
                new ConditionalEffect(new Kicked(),
                        new PerpetuallyChangeCastCostEffect(Subjects.cardsThisWay(StepKind.RETURN), 2)));
    }
}
