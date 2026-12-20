package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueAmongControlled;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "NCC", collectorNumber = "58")
@CardRegistration(set = "NCC", collectorNumber = "158")
public class DodgyJalopy extends Card {

    public DodgyJalopy() {
        GreatestManaValueAmongControlled greatestCreatureManaValue =
                new GreatestManaValueAmongControlled(new PermanentIsCreaturePredicate());
        addStaticEffect(new SetPowerToughnessToAmountEffect(greatestCreatureManaValue, new Fixed(5)));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new CrewCost(3), AnimatePermanentsEffect.crew()),
                "Crew 3"));

        addScavenge("{2}{G}");
    }
}
