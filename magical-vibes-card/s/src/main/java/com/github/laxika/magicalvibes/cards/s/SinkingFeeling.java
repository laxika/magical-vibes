package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.DoesntUntapEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnSourceCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "SHM", collectorNumber = "51")
public class SinkingFeeling extends Card {

    public SinkingFeeling() {
        target(TargetFilters.creature())
                // Enchanted creature doesn't untap during its controller's untap step.
                .addStaticEffect(DoesntUntapEffect.enchanted())
                // Enchanted creature has "{1}, Put a -1/-1 counter on this creature: Untap this creature."
                .addStaticEffect(new GrantActivatedAbilityEffect(
                        new ActivatedAbility(
                                false,
                                "{1}",
                                List.of(new PutCounterOnSourceCost(CounterType.MINUS_ONE_MINUS_ONE), new UntapPermanentsEffect(Subjects.source())),
                                "{1}, Put a -1/-1 counter on this creature: Untap this creature."
                        ),
                        Subjects.attachedCreature()
                ));
    }
}
