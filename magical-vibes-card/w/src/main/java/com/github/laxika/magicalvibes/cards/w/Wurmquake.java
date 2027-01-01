package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.ManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithAtLeastPoisonCounters;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "ONC", collectorNumber = "19")
@CardRegistration(set = "ONC", collectorNumber = "57")
public class Wurmquake extends Card {

    public Wurmquake() {
        addSpellEffect(wurmToken(new Fixed(1)));
        addSpellEffect(wurmToken(new OpponentsWithAtLeastPoisonCounters(3)));
        addCastingOption(new FlashbackCast("{8}{G}{G}"));
    }

    private CreateTokenEffect wurmToken(DynamicAmount amount) {
        return CreateTokenEffect.creature("Phyrexian Wurm", new ManaSpentToCast(), CardColor.GREEN,
                CardSubtype.PHYREXIAN, CardSubtype.WURM)
                .withAmount(amount).withKeywords(Keyword.TRAMPLE, Keyword.TOXIC);
    }
}
