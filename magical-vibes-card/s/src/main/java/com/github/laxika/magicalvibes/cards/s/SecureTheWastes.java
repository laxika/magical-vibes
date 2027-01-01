package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "DTK", collectorNumber = "36")
@CardRegistration(set = "SLD", collectorNumber = "1748")
@CardRegistration(set = "PIO", collectorNumber = "30")
@CardRegistration(set = "PIP", collectorNumber = "171")
@CardRegistration(set = "PIP", collectorNumber = "457")
@CardRegistration(set = "PIP", collectorNumber = "699")
@CardRegistration(set = "PIP", collectorNumber = "985")
@CardRegistration(set = "MOC", collectorNumber = "203")
public class SecureTheWastes extends Card {

    public SecureTheWastes() {
        addSpellEffect(CreateTokenEffect.creature("Warrior", 1, 1, CardColor.WHITE, CardSubtype.WARRIOR)
                .withAmount(new XValue()));
    }
}
