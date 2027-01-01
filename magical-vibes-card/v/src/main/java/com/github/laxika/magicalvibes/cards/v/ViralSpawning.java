package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ToxicEffect;

import java.util.List;

@CardRegistration(set = "ONE", collectorNumber = "194")
public class ViralSpawning extends Card {

    public ViralSpawning() {
        addSpellEffect(
                CreateTokenEffect.creature("Phyrexian Beast", 3, 3, CardColor.GREEN,
                        CardSubtype.PHYREXIAN, CardSubtype.BEAST)
                        .withKeywords(Keyword.TOXIC).withAbilities(List.of(StaticAbility.of(new ToxicEffect(1)))));
        addCastingOption(new FlashbackCast("{2}{G}", Conditions.anOpponent(Conditions.poisonCountersAtLeast(3))));
    }
}
