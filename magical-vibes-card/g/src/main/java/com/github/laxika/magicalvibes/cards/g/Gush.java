package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "MMQ", collectorNumber = "82")
@CardRegistration(set = "DD2", collectorNumber = "27")
@CardRegistration(set = "VMA", collectorNumber = "72")
@CardRegistration(set = "JVC", collectorNumber = "27")
@CardRegistration(set = "MB2", collectorNumber = "164")
public class Gush extends Card {

    public Gush() {
        addCastingOption(new AlternateHandCast(List.of(
                ReturnPermanentToHandCost.youControl(2, new PermanentHasSubtypePredicate(CardSubtype.ISLAND),
                        "Islands you control")
        )));
        addSpellEffect(new DrawCardEffect(2));
    }
}
