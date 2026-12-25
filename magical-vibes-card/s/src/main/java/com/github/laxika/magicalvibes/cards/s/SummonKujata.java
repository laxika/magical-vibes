package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.SagaChapterTargetGroup;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "FIC", collectorNumber = "61")
@CardRegistration(set = "FIC", collectorNumber = "199")
public class SummonKujata extends Card {

    public SummonKujata() {
        addTrigger(Triggers.chapter(1), DealDamageEffect.toTargetCreature(3));
        setSagaChapterTargetGroups(1, List.of(
                new SagaChapterTargetGroup(TargetFilters.creature(), 0, 2)));

        addTrigger(Triggers.chapter(2),
                ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()));
        setSagaChapterTargetGroups(2, List.of(
                new SagaChapterTargetGroup(TargetFilters.creature(), 0, 3)));

        addTrigger(Triggers.chapter(3),
                new DiscardEffect(1, Subjects.you()),
                new ConditionalEffect(HappenedThisWay.discarded(), QueueReflexiveAbilityEffect.withEventValue(
                        DealDamageEffect.to(Subjects.eachOpponent(), new EventValue()),
                        AmountThisWay.discardedManaValue())),
                new DrawCardEffect(2));
    }
}
