package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;


@CardRegistration(set = "ONE", collectorNumber = "134")
public class GleefulDemolition extends Card {

    public GleefulDemolition() {
        target(TargetFilters.artifact())
                .addSpellEffect(new DestroyTargetPermanentEffect(false,
                        CreateTokenEffect.creature("Phyrexian Goblin", 1, 1, CardColor.RED,
                                CardSubtype.PHYREXIAN, CardSubtype.GOBLIN), 3, true));
    }
}
