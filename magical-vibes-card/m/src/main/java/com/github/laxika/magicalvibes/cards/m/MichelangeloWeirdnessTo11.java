package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.AddOnePlusOneCountersEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TMT", collectorNumber = "121")
@CardRegistration(set = "TMT", collectorNumber = "214")
@CardRegistration(set = "TMT", collectorNumber = "288")
@CardRegistration(set = "TMT", collectorNumber = "298")
public class MichelangeloWeirdnessTo11 extends Card {

    public MichelangeloWeirdnessTo11() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), mutagenToken());
        addStaticEffect(new AddOnePlusOneCountersEffect());
    }

    private static CreateTokenEffect mutagenToken() {
        return CreateTokenEffect.artifact("Mutagen", CardSubtype.MUTAGEN)
                .withActivatedAbilities(List.of(
                new ActivatedAbility(
                        true,
                        "{1}",
                        List.of(
                                new SacrificeSelfCost(),
                                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE)),
                        "{1}, {T}, Sacrifice this token: Put a +1/+1 counter on target creature. Activate only as a sorcery.",
                        TargetFilters.creature(),
                        null,
                        null,
                        ActivationTimingRestriction.SORCERY_SPEED
                )
        ));
    }
}
