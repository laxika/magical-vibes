package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;

@CardRegistration(set = "YSOS", collectorNumber = "18")
public class ExpansiveReapplication extends Card {

    public ExpansiveReapplication() {
        setMinimumXValue(1);
        addSpellEffect(new CounterSpellEffect());
        addSpellEffect(ConjureCardsEffect.atRandomWithManaValue(
                CardType.CREATURE, new XValue(), ConjureDestination.ontoBattlefield()));
    }
}
