package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "BNG", collectorNumber = "133")
public class PheresBandRaiders extends Card {

    public PheresBandRaiders() {
        addTrigger(Triggers.becomesUntapped(),
                UnlessPaysEffect.youMayPay("{2}{G}",
                        CreateTokenEffect.creature("Centaur", 3, 3, CardColor.GREEN, CardSubtype.CENTAUR)
                                .withTypes(CardType.ENCHANTMENT)).withPrompt("Pay {2}{G} to create a 3/3 green Centaur enchantment creature token?"));
    }
}
