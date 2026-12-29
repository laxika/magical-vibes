package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;

@CardRegistration(set = "YDFT", collectorNumber = "23")
public class OrnateImitations extends Card {

    public OrnateImitations() {
        setMinimumXValue(1);
        addSpellEffect(ConjureCardsEffect.atRandomWithEachManaValueUpTo(CardType.CREATURE, new XValue(),
                ConjureDestination.ontoBattlefield()));
    }
}
