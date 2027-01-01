package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "RNA", collectorNumber = "11")
@CardRegistration(set = "DMC", collectorNumber = "101")
public class HeroOfPrecinctOne extends Card {

    public HeroOfPrecinctOne() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardIsMulticoloredPredicate()),
                CreateTokenEffect.creature("Human", 1, 1, CardColor.WHITE, CardSubtype.HUMAN));
    }
}
