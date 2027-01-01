package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;


@CardRegistration(set = "ZEN", collectorNumber = "123")
public class ElementalAppeal extends Card {

    public ElementalAppeal() {
        addStaticEffect(new KickerEffect("{5}"));
        addSpellEffect(CreateTokenEffect.creature("Elemental", 7, 1, CardColor.RED, CardSubtype.ELEMENTAL)
                .withKeywords(Keyword.TRAMPLE, Keyword.HASTE).exiledAtNextEndStep());
        addSpellEffect(new ConditionalEffect(new Kicked(),
                BoostEffect.each(Subjects.createdThisResolution(), 7, 0)));
    }
}
