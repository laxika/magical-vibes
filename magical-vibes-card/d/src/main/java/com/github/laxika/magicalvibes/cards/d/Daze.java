package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;

@CardRegistration(set = "NEM", collectorNumber = "30")
@CardRegistration(set = "DD2", collectorNumber = "23")
@CardRegistration(set = "EMA", collectorNumber = "44")
@CardRegistration(set = "JVC", collectorNumber = "23")
@CardRegistration(set = "MP2", collectorNumber = "12")
@CardRegistration(set = "SLD", collectorNumber = "1934")
@CardRegistration(set = "MB2", collectorNumber = "26")
@CardRegistration(set = "SOA", collectorNumber = "15")
public class Daze extends Card {

    public Daze() {
        addCastingOption(new AlternateHandCast(List.of(
                ReturnPermanentToHandCost.youControl(new PermanentHasSubtypePredicate(CardSubtype.ISLAND), "Island you control")
        )));
        addSpellEffect(UnlessPaysEffect.counterUnlessPays(1));
    }
}
