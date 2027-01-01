package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;


@CardRegistration(set = "FIN", collectorNumber = "14")
public class TheCrystalsChosen extends Card {

    public TheCrystalsChosen() {
        // Create four 1/1 colorless Hero creature tokens.
        addSpellEffect(CreateTokenEffect.colorlessCreature("Hero", 1, 1, CardSubtype.HERO).withAmount(4));

        // Put a +1/+1 counter on each creature you control.
        addSpellEffect(PutCountersEffect.onEachYouControl(CounterType.PLUS_ONE_PLUS_ONE, 1, new PermanentIsCreaturePredicate()));
    }
}
