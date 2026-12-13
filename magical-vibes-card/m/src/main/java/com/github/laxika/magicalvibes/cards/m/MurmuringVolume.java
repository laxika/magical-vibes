package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "174")
public class MurmuringVolume extends Card {

    public MurmuringVolume() {
        // {T}: Add one mana of any color.
        addActivatedAbility(ManaAbilities.tapForAnyColor());

        // {2}, {T}, Discard a card: Draw a card.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(new DiscardCardTypeCost(null, null), new DrawCardEffect()),
                "{2}, {T}, Discard a card: Draw a card."
        ));
    }
}
