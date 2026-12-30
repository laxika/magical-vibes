package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

import java.util.List;

@CardRegistration(set = "PCY", collectorNumber = "34")
@CardRegistration(set = "DDF", collectorNumber = "70")
@CardRegistration(set = "UMA", collectorNumber = "55")
@CardRegistration(set = "MB2", collectorNumber = "243")
public class Foil extends Card {

    public Foil() {
        addCastingOption(new AlternateHandCast(List.of(
                new DiscardCardTypeCost(new CardSubtypePredicate(CardSubtype.ISLAND), "Island"),
                new DiscardCardTypeCost(null, null))));
        addSpellEffect(new CounterSpellEffect());
    }
}
