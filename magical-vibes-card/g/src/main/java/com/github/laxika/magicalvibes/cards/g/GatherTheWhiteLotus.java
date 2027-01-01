package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;


@CardRegistration(set = "TLA", collectorNumber = "20")
public class GatherTheWhiteLotus extends Card {

    public GatherTheWhiteLotus() {
        addSpellEffect(CreateTokenEffect.creature("Ally", 1, 1, CardColor.WHITE, CardSubtype.ALLY)
                .withAmount(new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.PLAINS), CountScope.CONTROLLER)));
        addSpellEffect(new ScryEffect(2));
    }
}
