package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.ColorsAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "ECC", collectorNumber = "15")
@CardRegistration(set = "ECC", collectorNumber = "35")
public class ElementalSpectacle extends Card {

    public ElementalSpectacle() {
        addSpellEffect(
                CreateTokenEffect.creature("Elemental", 5, 5, List.of(CardColor.RED, CardColor.GREEN),
                        CardSubtype.ELEMENTAL)
                        .withAmount(new ColorsAmongControlledPermanents()));
        addSpellEffect(new GainLifeEffect(
                new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER)));
    }
}
