package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;

import java.util.List;

@CardRegistration(set = "EOE", collectorNumber = "159")
public class RustHarvester extends Card {

    public RustHarvester() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(
                        ExileCardsFromGraveyardCost.one(CardType.ARTIFACT),
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                        DealDamageEffect.toAnyTarget(new SourcePower())
                ),
                "{2}, {T}, Exile an artifact card from your graveyard: Put a +1/+1 counter on this creature, then it deals damage equal to its power to any target."
        ));
    }
}
