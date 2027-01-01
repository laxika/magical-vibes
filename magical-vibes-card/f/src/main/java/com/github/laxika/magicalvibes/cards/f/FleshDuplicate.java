package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect.When;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WHO", collectorNumber = "44")
@CardRegistration(set = "WHO", collectorNumber = "359")
@CardRegistration(set = "WHO", collectorNumber = "649")
@CardRegistration(set = "WHO", collectorNumber = "950")
public class FleshDuplicate extends Card {

    private static final CopyExceptions VANISHING_3 = CopyExceptions.withKeywords(Keyword.VANISHING)
            .alsoWithAbilities(
                    StaticAbility.of(new EnterWithCountersEffect(CounterType.TIME, new Fixed(3))),
                    // "If this permanent has a time counter on it" (CR 702.63a).
                    new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU),
                            TriggerOptions.DEFAULT.withInterveningIf(
                                    Conditions.countersOnSourceAtLeast(1, CounterType.TIME)),
                            RemoveCountersEffect.fromSelf(CounterType.TIME, 1)));

    public FleshDuplicate() {
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .exceptWhen(When.COPIED_LACKS_VANISHING, VANISHING_3));
    }
}
