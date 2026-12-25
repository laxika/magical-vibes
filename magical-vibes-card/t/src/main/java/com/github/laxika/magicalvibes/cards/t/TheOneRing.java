package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.condition.WasCast;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerHasProtectionEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "HOC", collectorNumber = "44")
@CardRegistration(set = "HOC", collectorNumber = "84")
public class TheOneRing extends Card {

    public TheOneRing() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(new WasCast(true)),
                GrantStaticEffectToPlayerEffect.untilYourNextTurn(
                        new PlayerHasProtectionEffect(PlayerHasProtectionEffect.Quality.EVERYTHING)));

        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new LoseLifeEffect(new CountersOnSource(CounterType.BURDEN), Subjects.you()));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        PutCountersEffect.onSelf(CounterType.BURDEN),
                        new DrawCardEffect(new CountersOnSource(CounterType.BURDEN))
                ),
                "{T}: Put a burden counter on The One Ring, then draw a card for each burden counter on The One Ring."
        ));
    }
}
