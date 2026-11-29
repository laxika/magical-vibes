package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "DTK", collectorNumber = "64")
public class MysticMeditation extends Card {

    public MysticMeditation() {
        addSpellEffect(new DrawCardEffect(3));
        addSpellEffect(UnlessPaysEffect.unlessYouPay(new DiscardCardTypeCost(new CardTypePredicate(CardType.CREATURE), "creature"),
                new DiscardEffect(2, Subjects.you())));
    }
}
