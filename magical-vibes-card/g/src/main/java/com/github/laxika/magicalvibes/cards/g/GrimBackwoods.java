package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "DKA", collectorNumber = "156")
@CardRegistration(set = "SOC", collectorNumber = "377")
@CardRegistration(set = "SLD", collectorNumber = "354")
@CardRegistration(set = "SLD", collectorNumber = "968")
@CardRegistration(set = "C13", collectorNumber = "292")
@CardRegistration(set = "C15", collectorNumber = "288")
@CardRegistration(set = "C18", collectorNumber = "251")
@CardRegistration(set = "DSC", collectorNumber = "281")
@CardRegistration(set = "C20", collectorNumber = "278")
@CardRegistration(set = "BLC", collectorNumber = "309")
@CardRegistration(set = "CMA", collectorNumber = "254")
public class GrimBackwoods extends Card {

    public GrimBackwoods() {
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        // {2}{B}{G}, {T}, Sacrifice a creature: Draw a card.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{B}{G}",
                List.of(SacrificePermanentCost.creature(), new DrawCardEffect(1)),
                "{2}{B}{G}, {T}, Sacrifice a creature: Draw a card."
        ));
    }
}
