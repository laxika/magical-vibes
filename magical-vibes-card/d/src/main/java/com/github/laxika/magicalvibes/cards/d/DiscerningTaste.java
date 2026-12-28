package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;

@CardRegistration(set = "MH2", collectorNumber = "82")
public class DiscerningTaste extends Card {

    public DiscerningTaste() {
        addSpellEffect(LookAtTopCardsEffect.chooseNToHandRestToGraveyard(4, 1));
        addSpellEffect(new GainLifeEffect(AmountThisWay.greatestPowerPutIntoGraveyard(
                new CardTypePredicate(CardType.CREATURE))));
    }
}
