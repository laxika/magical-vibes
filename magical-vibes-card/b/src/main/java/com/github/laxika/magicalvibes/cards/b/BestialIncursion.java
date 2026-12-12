package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "98")
public class BestialIncursion extends Card {

    public BestialIncursion() {
        addSpellEffect(new CreateTokenEffect("Beast", 4, 4, CardColor.GREEN,
                List.of(CardSubtype.BEAST), Set.of(Keyword.TRAMPLE), Set.of()));
        addCastingOption(new FlashbackCast("{5}{G}"));
    }
}
