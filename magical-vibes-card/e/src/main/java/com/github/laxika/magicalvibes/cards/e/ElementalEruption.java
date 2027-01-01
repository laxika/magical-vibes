package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "OTC", collectorNumber = "27")
@CardRegistration(set = "OTC", collectorNumber = "63")
public class ElementalEruption extends Card {

    public ElementalEruption() {
        addSpellEffect(
                CreateTokenEffect.creature("Dragon Elemental", 4, 4, CardColor.RED,
                        CardSubtype.DRAGON, CardSubtype.ELEMENTAL)
                        .withKeywords(Keyword.FLYING, Keyword.PROWESS));
        addTrigger(Triggers.youCastThisSpell(), CopyTriggeringSpellEffect.storm());
    }
}
