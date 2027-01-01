package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Freerunning;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "ACR", collectorNumber = "3")
public class DistractTheGuards extends Card {

    public DistractTheGuards() {
        addCastingOption(new AlternateHandCast(
                "{1}{W}", new Freerunning(), false));
        addSpellEffect(
                CreateTokenEffect.creature("Human Rogue", 1, 1, CardColor.WHITE, CardSubtype.HUMAN, CardSubtype.ROGUE)
                        .withAmount(3));
    }
}
