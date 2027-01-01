package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;


@CardRegistration(set = "ROE", collectorNumber = "140")
public class DevastatingSummons extends Card {

    public DevastatingSummons() {
        addCastingCost(SacrificePermanentCost.anyNumber(new PermanentIsLandPredicate()));
        addSpellEffect(CreateTokenEffect.creature("Elemental", new XValue(), CardColor.RED, CardSubtype.ELEMENTAL)
                .withAmount(2));
    }
}
