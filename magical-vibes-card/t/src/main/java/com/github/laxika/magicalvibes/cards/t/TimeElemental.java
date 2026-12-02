package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "5ED", collectorNumber = "129")
@CardRegistration(set = "4ED", collectorNumber = "108")
@CardRegistration(set = "LEG", collectorNumber = "81")
@CardRegistration(set = "ME1", collectorNumber = "53")
public class TimeElemental extends Card {

    public TimeElemental() {
        // When this creature attacks or blocks, at end of combat, sacrifice it and it deals 5 damage to you.
        addTrigger(List.of(Triggers.attacks(), Triggers.blocks()), TriggerOptions.ONE_OR_MORE,
                RegisterDelayedStepTriggerEffect.atNext(Triggers.endOfCombat(),
                        new SacrificeSelfEffect(), DealDamageEffect.to(Subjects.you(), 5)));

        // {2}{U}{U}, {T}: Return target permanent that isn't enchanted to its owner's hand.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{U}{U}",
                List.of(ReturnToHandEffect.target()),
                "{2}{U}{U}, {T}: Return target permanent that isn't enchanted to its owner's hand.",
                new PermanentPredicateTargetFilter(
                        new PermanentNotPredicate(new PermanentIsEnchantedPredicate()),
                        "Target must be a permanent that isn't enchanted")));
    }
}
