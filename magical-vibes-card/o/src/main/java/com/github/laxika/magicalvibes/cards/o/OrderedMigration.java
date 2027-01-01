package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.BasicLandTypesAmongControlledLands;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "INV", collectorNumber = "258")
public class OrderedMigration extends Card {

    public OrderedMigration() {
        addSpellEffect(CreateTokenEffect.creature("Bird", 1, 1, CardColor.BLUE, CardSubtype.BIRD)
                .withAmount(new BasicLandTypesAmongControlledLands()).withKeywords(Keyword.FLYING));
    }
}
