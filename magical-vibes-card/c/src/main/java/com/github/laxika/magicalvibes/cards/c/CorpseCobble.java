package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "MID", collectorNumber = "214")
@CardRegistration(set = "DBL", collectorNumber = "214")
public class CorpseCobble extends Card {

    public CorpseCobble() {
        addCastingCost(SacrificePermanentCost.anyNumber(new PermanentIsCreaturePredicate()).trackingPower());
        addSpellEffect(
                CreateTokenEffect.creature("Zombie", new XValue(), List.of(CardColor.BLUE, CardColor.BLACK),
                        CardSubtype.ZOMBIE)
                        .withKeywords(Keyword.MENACE));
        addCastingOption(new FlashbackCast("{3}{U}{B}"));
    }
}
