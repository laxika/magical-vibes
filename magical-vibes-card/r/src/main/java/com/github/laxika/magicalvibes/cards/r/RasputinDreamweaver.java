package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.SourceStartedTurnUntapped;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CounterLimitEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersOnSourceCardEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LEG", collectorNumber = "253")
@CardRegistration(set = "ME3", collectorNumber = "170")
public class RasputinDreamweaver extends Card {

    public RasputinDreamweaver() {
        addStaticEffect(new CounterLimitEffect(CounterType.DREAM, 7));

        addStaticEffect(new EnterWithCountersEffect(CounterType.DREAM, new Fixed(7)));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.DREAM),
                        new AwardManaEffect(ManaColor.COLORLESS)
                ),
                "Remove a dream counter from Rasputin: Add {C}."
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.DREAM),
                        PreventDamageEffect.to(Subjects.source()).preventingNext(1)
                ),
                "Remove a dream counter from Rasputin: Prevent the next 1 damage that would be dealt to Rasputin this turn."
        ));

        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(new SourceStartedTurnUntapped()),
                new PutCountersOnSourceCardEffect(CounterType.DREAM));
    }
}
