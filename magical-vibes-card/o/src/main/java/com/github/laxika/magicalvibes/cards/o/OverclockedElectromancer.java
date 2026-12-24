package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.amount.DamageDealtToTargetPermanentThisTurn;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtExcessDamageThisTurnPredicate;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentMatches;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.EnergyCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M3C", collectorNumber = "58")
@CardRegistration(set = "M3C", collectorNumber = "110")
public class OverclockedElectromancer extends Card {

    public OverclockedElectromancer() {
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU), UnlessPaysEffect.youMayPay(new PayEnergyCost(3),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, 1))
                .withPrompt("Pay {E}{E}{E} to put a +1/+1 counter on Overclocked Electromancer?"));

        addTrigger(Triggers.attacks(),
                BoostEffect.self(new SourcePower(), new Fixed(0)));

        addTrigger(Triggers.dealsCombatDamageToCreature(),
                TriggerOptions.DEFAULT.withInterveningIf(
                        new TriggeringPermanentMatches(new PermanentDealtExcessDamageThisTurnPredicate())),
                new EnergyCountersEffect(DamageDealtToTargetPermanentThisTurn.excess()));
    }
}
