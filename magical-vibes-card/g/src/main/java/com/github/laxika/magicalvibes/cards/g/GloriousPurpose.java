package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MSC", collectorNumber = "31")
@CardRegistration(set = "MSC", collectorNumber = "330")
public class GloriousPurpose extends Card {

    public GloriousPurpose() {
        addTrigger(Triggers.creatureYouControlConnives(), SequenceEffect.of(
                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE),
                PutCountersEffect.onSelf(CounterType.PLAN)));

        // "When the sixth plan counter is put on this enchantment" is qualified by the counter placement
        // itself, so the threshold is checked only when the counter is put, not again on resolution.
        addTrigger(Triggers.countersPutOnThis(), TriggerOptions.DEFAULT.withEventCondition(
                Conditions.countersOnSourceAtLeast(6, CounterType.PLAN)),
                SequenceEffect.of(new SacrificeSelfEffect(),
                        new ConditionalEffect(HappenedThisWay.sacrificed(), SequenceEffect.of(
                                ExileTopCardOfOwnLibraryEffect.of(Subjects.you(), 4),
                                CastCardsWithoutPayingManaCostEffect.anyNumber(Subjects.cardsThisWay(StepKind.EXILE)),
                                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.EXILE))))));
    }
}
