package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "SNC", collectorNumber = "152")
public class LuxuriousLibation extends Card {

    public LuxuriousLibation() {
        target(TargetFilters.creature())
                .addSpellEffect(BoostEffect.target(new XValue(), new XValue()));
        addSpellEffect(
                CreateTokenEffect.creature("Citizen", 1, 1, List.of(CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.CITIZEN));
    }
}
