package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.ImprintedCardManaValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.GainActivatedAbilitiesOfExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "WHO", collectorNumber = "135")
@CardRegistration(set = "WHO", collectorNumber = "419")
@CardRegistration(set = "WHO", collectorNumber = "740")
@CardRegistration(set = "WHO", collectorNumber = "1010")
public class IdrisSoulOfTheTARDIS extends Card {

    public IdrisSoulOfTheTARDIS() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.TIME, new Fixed(3)));
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.countersOnSourceAtLeast(1, CounterType.TIME)),
                RemoveCountersEffect.fromSelf(CounterType.TIME, 1));
        PermanentPredicate anotherArtifact = new PermanentAllOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(), anotherArtifact),
                        "another artifact you control").toExileUntilThisLeaves(),
                new ExileTargetPermanentUntilSourceLeavesEffect(true, null, false, false, false,
                        Subjects.thisWay(StepKind.CHOOSE)));
        addStaticEffect(GainActivatedAbilitiesOfExiledCardsEffect.andTriggered(
                Subjects.exiledWithSourceBy(CardSubject.ExiledWithSource.IMPRINT, null)));
        addStaticEffect(BoostEffect.self(
                new ImprintedCardManaValue(), new ImprintedCardManaValue()));
    }
}
