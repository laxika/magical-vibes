package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "BNG", collectorNumber = "109")
public class SatyrNyxSmith extends Card {

    public SatyrNyxSmith() {
        addTrigger(Triggers.becomesUntapped(),
                UnlessPaysEffect.youMayPay("{2}{R}",
                        CreateTokenEffect.creature("Elemental", 3, 1, CardColor.RED, CardSubtype.ELEMENTAL)
                                .withTypes(CardType.ENCHANTMENT).withKeywords(Keyword.HASTE)).withPrompt("Pay {2}{R} to create a 3/1 red Elemental enchantment creature token with haste?"));
    }
}
