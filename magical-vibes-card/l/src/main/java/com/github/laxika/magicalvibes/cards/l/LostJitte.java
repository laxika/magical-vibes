package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BIG", collectorNumber = "23")
public class LostJitte extends Card {

    public LostJitte() {
        addTrigger(Triggers.equippedCreatureDealsCombatDamage(),
                PutCountersEffect.onSelf(CounterType.CHARGE));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.CHARGE),
                        new UntapPermanentsEffect(Subjects.target(), new PermanentIsLandPredicate())
                ),
                "Remove a charge counter from Lost Jitte: Untap target land.",
                TargetFilters.land()
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.CHARGE),
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target())
                ),
                "Remove a charge counter from Lost Jitte: Target creature can't block this turn.",
                TargetFilters.creature()
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.CHARGE),
                        new PutCountersEffect(Subjects.attached(), CounterType.PLUS_ONE_PLUS_ONE)
                ),
                "Remove a charge counter from Lost Jitte: Put a +1/+1 counter on equipped creature."
        ));

        addActivatedAbility(new EquipActivatedAbility("{1}"));
    }
}
