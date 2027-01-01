package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MOM", collectorNumber = "28")
@CardRegistration(set = "MOM", collectorNumber = "347")
@CardRegistration(set = "FRF", collectorNumber = "20")
@CardRegistration(set = "2X2", collectorNumber = "21")
@CardRegistration(set = "TDC", collectorNumber = "125")
public class MonasteryMentor extends Card {

    public MonasteryMentor() {
        CreateTokenEffect monkToken = CreateTokenEffect.creature("Monk", 1, 1, CardColor.WHITE, CardSubtype.MONK)
                .withKeywords(Keyword.PROWESS);

        addTrigger(Triggers.youCastSpell().withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                monkToken);
    }
}
