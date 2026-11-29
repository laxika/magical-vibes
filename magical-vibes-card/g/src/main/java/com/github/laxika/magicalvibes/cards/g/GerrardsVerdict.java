package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;

@CardRegistration(set = "APC", collectorNumber = "102")
@CardRegistration(set = "DMR", collectorNumber = "190")
public class GerrardsVerdict extends Card {

    public GerrardsVerdict() {
        addSpellEffect(new DiscardEffect(2, Subjects.targetPlayer()));
        addSpellEffect(new GainLifeEffect(new Scaled(
                AmountThisWay.discardedCards(new CardTypePredicate(CardType.LAND)), 3)));
    }
}
