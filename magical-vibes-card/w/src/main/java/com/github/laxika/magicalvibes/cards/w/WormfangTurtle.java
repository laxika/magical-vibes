package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnAllCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "JUD", collectorNumber = "60")
public class WormfangTurtle extends Card {

    public WormfangTurtle() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChoosePermanentsEffect.exactly(1,
                        Subjects.controlledBy(Subjects.you(), new PermanentIsLandPredicate()), "a land you control").toExile(),
                new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)).withSource());
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS),
                new ReturnAllCardsExiledWithSourceEffect());
    }
}
