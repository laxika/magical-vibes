package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.List;

@CardRegistration(set = "TSP", collectorNumber = "266")
@CardRegistration(set = "CMD", collectorNumber = "263")
@CardRegistration(set = "CM2", collectorNumber = "226")
public class Triskelavus extends Card {

    public Triskelavus() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(3)));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.PLUS_ONE_PLUS_ONE),
                        CreateTokenEffect.colorlessCreature("Triskelavite", 1, 1, CardSubtype.TRISKELAVITE)
                                .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING)
                                .withActivatedAbilities(List.of(new ActivatedAbility(
                                        false,
                                        null,
                                        List.of(new SacrificeSelfCost(), DealDamageEffect.toAnyTarget(1)),
                                        "Sacrifice this token: This token deals 1 damage to any target."
                                )))
                ),
                "{1}, Remove a +1/+1 counter from this creature: Create a 1/1 colorless Triskelavite artifact creature token with flying."
        ));
    }
}
