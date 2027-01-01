package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "BNG", collectorNumber = "14")
public class GodFavoredGeneral extends Card {

    public GodFavoredGeneral() {
        addTrigger(Triggers.becomesUntapped(),
                UnlessPaysEffect.youMayPay("{2}{W}",
                        CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER).withAmount(2)
                                .withTypes(CardType.ENCHANTMENT)).withPrompt("Pay {2}{W} to create two 1/1 white Soldier enchantment creature tokens?"));
    }
}
