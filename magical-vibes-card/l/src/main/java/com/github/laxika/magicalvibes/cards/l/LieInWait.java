package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "TDM", collectorNumber = "203")
public class LieInWait extends Card {

    public LieInWait() {
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(
                CardType.CREATURE)));
        target(TargetFilters.creature())
                .addSpellEffect(DealDamageEffect.toTargetCreature(AmountThisWay.returnedPower()));
    }
}
