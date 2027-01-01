package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PoisonCounters;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "NPH", collectorNumber = "119")
@CardRegistration(set = "ONC", collectorNumber = "111")
public class PhyrexianSwarmlord extends Card {

    public PhyrexianSwarmlord() {
        // At the beginning of your upkeep, create a 1/1 green Phyrexian Insect creature
        // token with infect for each poison counter your opponents have.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                CreateTokenEffect.creature("Phyrexian Insect", 1, 1, CardColor.GREEN,
                        CardSubtype.PHYREXIAN, CardSubtype.INSECT)
                        .withAmount(new PoisonCounters(CountScope.OPPONENTS)).withKeywords(Keyword.INFECT));
    }
}
