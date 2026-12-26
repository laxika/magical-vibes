package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.GemstoneCavernsStartOnBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;

import java.util.List;

@CardRegistration(set = "TSP", collectorNumber = "274")
@CardRegistration(set = "TSR", collectorNumber = "280")
@CardRegistration(set = "EOS", collectorNumber = "16")
@CardRegistration(set = "EOS", collectorNumber = "61")
@CardRegistration(set = "EOS", collectorNumber = "106")
@CardRegistration(set = "EOS", collectorNumber = "151")
@CardRegistration(set = "LTC", collectorNumber = "364")
@CardRegistration(set = "LTC", collectorNumber = "394")
public class GemstoneCaverns extends Card {

    public GemstoneCaverns() {
        addStaticEffect(new MayEffect(
                new GemstoneCavernsStartOnBattlefieldEffect(),
                "Begin the game with Gemstone Caverns on the battlefield?"));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.COLORLESS)),
                "{T}: Add {C}."
        ).withActivationCondition(
                new NotCondition(Conditions.countersOnSourceAtLeast(1, CounterType.LUCK)),
                "Activate only if Gemstone Caverns has no luck counters on it."));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardAnyColorManaEffect()),
                "{T}: Add one mana of any color."
        ).withActivationCondition(
                Conditions.countersOnSourceAtLeast(1, CounterType.LUCK),
                "Activate only if Gemstone Caverns has a luck counter on it."));
    }
}
