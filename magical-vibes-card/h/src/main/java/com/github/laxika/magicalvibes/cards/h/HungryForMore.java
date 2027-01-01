package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;

import java.util.List;

@CardRegistration(set = "MID", collectorNumber = "228")
@CardRegistration(set = "DBL", collectorNumber = "228")
public class HungryForMore extends Card {

    public HungryForMore() {
        addSpellEffect(
                CreateTokenEffect.creature("Vampire", 3, 1, List.of(CardColor.BLACK, CardColor.RED),
                        CardSubtype.VAMPIRE)
                        .withKeywords(Keyword.TRAMPLE, Keyword.LIFELINK, Keyword.HASTE));
        addSpellEffect(new SacrificeCreatedPermanentsAtEndStepEffect());
        addCastingOption(new FlashbackCast("{1}{B}{R}"));
    }
}
