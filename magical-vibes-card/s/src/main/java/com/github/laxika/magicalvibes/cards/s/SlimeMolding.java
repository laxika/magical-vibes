package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "RTR", collectorNumber = "135")
@CardRegistration(set = "MM3", collectorNumber = "137")
public class SlimeMolding extends Card {

    public SlimeMolding() {
        addSpellEffect(CreateTokenEffect.creature("Ooze", new XValue(), CardColor.GREEN, CardSubtype.OOZE));
    }
}
