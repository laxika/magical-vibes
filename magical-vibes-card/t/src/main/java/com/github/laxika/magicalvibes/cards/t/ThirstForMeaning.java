package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "THB", collectorNumber = "74")
@CardRegistration(set = "THB", collectorNumber = "354")
@CardRegistration(set = "DSC", collectorNumber = "129")
public class ThirstForMeaning extends Card {

    public ThirstForMeaning() {
        addSpellEffect(new DrawCardEffect(3));
        addSpellEffect(UnlessPaysEffect.unlessYouPay(new DiscardCardTypeCost(new CardTypePredicate(CardType.ENCHANTMENT), "enchantment"),
                new DiscardEffect(2, Subjects.you())));
    }
}
