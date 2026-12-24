package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "RAV", collectorNumber = "17")
public class FestivalOfTheGuildpact extends Card {

    public FestivalOfTheGuildpact() {
        addSpellEffect(PreventDamageEffect.toYou().preventingNext(new XValue()));
        addSpellEffect(new DrawCardEffect());
    }
}
