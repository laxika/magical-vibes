package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "BNG", collectorNumber = "30")
public class AerieWorshippers extends Card {

    public AerieWorshippers() {
        addTrigger(Triggers.becomesUntapped(),
                UnlessPaysEffect.youMayPay("{2}{U}",
                        CreateTokenEffect.creature("Bird", 2, 2, CardColor.BLUE, CardSubtype.BIRD)
                                .withTypes(CardType.ENCHANTMENT).withKeywords(Keyword.FLYING)).withPrompt("Pay {2}{U} to create a 2/2 blue Bird enchantment creature token?"));
    }
}
