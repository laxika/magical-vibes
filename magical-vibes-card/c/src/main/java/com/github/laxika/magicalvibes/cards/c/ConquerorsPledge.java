package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;


@CardRegistration(set = "ZEN", collectorNumber = "8")
public class ConquerorsPledge extends Card {

    public ConquerorsPledge() {
        addStaticEffect(new KickerEffect("{6}"));
        addSpellEffect(new ConditionalReplacementEffect(new Kicked(),
                CreateTokenEffect.creature("Kor Soldier", 1, 1, CardColor.WHITE, CardSubtype.KOR, CardSubtype.SOLDIER)
                        .withAmount(6),
                CreateTokenEffect.creature("Kor Soldier", 1, 1, CardColor.WHITE, CardSubtype.KOR, CardSubtype.SOLDIER)
                        .withAmount(12)
        ));
    }
}
