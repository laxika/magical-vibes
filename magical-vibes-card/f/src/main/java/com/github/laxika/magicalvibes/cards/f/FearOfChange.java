package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YDSK", collectorNumber = "21")
public class FearOfChange extends Card {

    public FearOfChange() {
        SequenceEffect effect = SequenceEffect.of(
                ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(), new PermanentAllOfPredicate(
                        List.of(new PermanentIsCreaturePredicate(),
                                new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())))),
                        "another creature you control").toExile(),
                new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)),
                new ConditionalEffect(HappenedThisWay.exiled(), ConjureCardsEffect.atRandomWithManaValue(
                        CardType.CREATURE, new Sum(new Fixed(2), AmountThisWay.exiledManaValue()),
                        ConjureDestination.ontoBattlefield())));
        addTrigger(Triggers.enters(ObjectRelation.THIS), effect);
        addTrigger(Triggers.dies(ObjectRelation.THIS), effect);
    }
}
