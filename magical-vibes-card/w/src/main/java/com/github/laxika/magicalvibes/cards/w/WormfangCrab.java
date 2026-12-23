package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnAllCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "JUD", collectorNumber = "56")
public class WormfangCrab extends Card {

    public WormfangCrab() {
        addStaticEffect(new CantBeBlockedEffect());
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChoosePlayerEffect.opponent(),
                ChoosePermanentsEffect.exactly(1,
                                Subjects.controlledBy(Subjects.you(),
                                        new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())),
                                "a permanent its controller controls to exile")
                        .chosenBy(Subjects.playersThisWay(StepKind.CHOOSE)).toExile(),
                new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)).withSource());
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS),
                new ReturnAllCardsExiledWithSourceEffect());
    }
}
