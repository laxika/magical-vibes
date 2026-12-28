package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "EOE", collectorNumber = "115")
public class SotheraTheSupervoid extends Card {

    public SotheraTheSupervoid() {
        addTrigger(Triggers.creatureDies(ObjectRelation.YOU_CONTROL),
                ChoosePermanentsEffect.eachChoosesOne(Subjects.eachOpponent(),
                        Subjects.controlledBy(Subjects.eachOpponent(), new PermanentIsCreaturePredicate()),
                        "a creature"),
                new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)).withSource());
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(
                        Conditions.anyPlayer(Conditions.controlsAtMost(0, new PermanentIsCreaturePredicate()))),
                SequenceEffect.of(
                        new SacrificeSelfEffect(),
                        PutCardsOntoBattlefieldEffect.oneOf(
                                Subjects.exiledWithSourceMatching(new CardTypePredicate(CardType.CREATURE)),
                                put -> put.withEntryCounter(CounterType.PLUS_ONE_PLUS_ONE, 2, null))));
    }
}
