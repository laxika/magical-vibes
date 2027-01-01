package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "JUD", collectorNumber = "88")
public class FirecatBlitz extends Card {

    public FirecatBlitz() {
        addSpellEffect(
                CreateTokenEffect.creature("Elemental Cat", 1, 1, CardColor.RED, CardSubtype.ELEMENTAL, CardSubtype.CAT)
                        .withAmount(new XValue()).withKeywords(Keyword.HASTE).exiledAtNextEndStep());
        addCastingOption(new FlashbackCast("{R}{R}", List.of(
                SacrificePermanentCost.x(new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN)))));
    }
}
