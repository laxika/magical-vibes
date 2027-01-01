package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.ColorsSpentToCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "MH2", collectorNumber = "70")
public class SweepTheSkies extends Card {

    public SweepTheSkies() {
        addSpellEffect(CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER)
                .withAmount(new ColorsSpentToCast()).withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING));
    }
}
