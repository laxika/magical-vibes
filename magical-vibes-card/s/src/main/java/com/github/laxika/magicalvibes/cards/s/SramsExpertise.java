package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastAnySpellFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;


@CardRegistration(set = "AER", collectorNumber = "24")
@CardRegistration(set = "KLR", collectorNumber = "33")
public class SramsExpertise extends Card {

    public SramsExpertise() {
        addSpellEffect(CreateTokenEffect.colorlessCreature("Servo", 1, 1, CardSubtype.SERVO).withAmount(3)
                .withTypes(CardType.ARTIFACT));
        addSpellEffect(new MayCastAnySpellFromHandWithoutPayingManaCostEffect(
                new CardMaxManaValuePredicate(3)));
    }
}
