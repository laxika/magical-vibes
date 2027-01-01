package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "NEC", collectorNumber = "11")
@CardRegistration(set = "NEC", collectorNumber = "47")
public class AccessDenied extends Card {

    public AccessDenied() {
        addSpellEffect(new CounterSpellEffect());
        addSpellEffect(CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER)
                .withAmount(new TargetSpellManaValue()).withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING));
    }
}
