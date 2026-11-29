package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.CountersOnTriggeringPermanent;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalCounterToTriggeringCreatureSpellEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterGlobalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FIC", collectorNumber = "8")
@CardRegistration(set = "FIC", collectorNumber = "192")
@CardRegistration(set = "FIC", collectorNumber = "208")
@CardRegistration(set = "FIC", collectorNumber = "216")
@CardRegistration(set = "FIC", collectorNumber = "227")
public class YunaGrandSummoner extends Card {

    public YunaGrandSummoner() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new AwardAnyColorManaEffect(),
                        RegisterGlobalTriggeredAbilityEffect.nextThisTurn(new TriggeredAbility(
                                Triggers.youCastSpell().withFilter(new CardTypePredicate(CardType.CREATURE)),
                                new GrantAdditionalCounterToTriggeringCreatureSpellEffect(CounterType.PLUS_ONE_PLUS_ONE,
                                        new Fixed(2))))
                ),
                "{T}: Add one mana of any color. When you next cast a creature spell this turn, that creature enters with two additional +1/+1 counters on it."
        ));

        addTrigger(Triggers.dies(new PermanentHasCountersPredicate(CounterType.ANY), ObjectRelation.ANOTHER_YOU_CONTROL),
                new MayEffect(
                                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE,
                                        new CountersOnTriggeringPermanent(), null, new PermanentIsCreaturePredicate(), false, null, false),
                                "Put that many +1/+1 counters on target creature?"
                        ));
    }
}
