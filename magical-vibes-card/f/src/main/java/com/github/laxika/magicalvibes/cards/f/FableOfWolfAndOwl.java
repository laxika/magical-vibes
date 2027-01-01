package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "EVE", collectorNumber = "150")
public class FableOfWolfAndOwl extends Card {

    public FableOfWolfAndOwl() {
        // Whenever you cast a green spell, you may create a 2/2 green Wolf creature token.
        addTrigger(Triggers.youCastSpell().withFilter(new CardColorPredicate(CardColor.GREEN)),
                new MayEffect(
                        CreateTokenEffect.creature("Wolf", 2, 2, CardColor.GREEN,
                                CardSubtype.WOLF), "Create a 2/2 green Wolf creature token?"));

        // Whenever you cast a blue spell, you may create a 1/1 blue Bird creature token with flying.
        addTrigger(Triggers.youCastSpell().withFilter(new CardColorPredicate(CardColor.BLUE)),
                new MayEffect(CreateTokenEffect.creature("Bird", 1, 1, CardColor.BLUE, CardSubtype.BIRD)
                        .withKeywords(Keyword.FLYING), "Create a 1/1 blue Bird creature token with flying?"));
    }
}
