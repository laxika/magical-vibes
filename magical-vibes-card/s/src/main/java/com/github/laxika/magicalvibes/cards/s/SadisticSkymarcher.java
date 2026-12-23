package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

@CardRegistration(set = "RIX", collectorNumber = "85")
public class SadisticSkymarcher extends Card {

    public SadisticSkymarcher() {
        // As an additional cost to cast this spell, reveal a Vampire card from your hand or pay {1}.
        // Flying and lifelink are auto-loaded from Scryfall.
        addCastingCost(AnyOfCost.of(
                new RevealCardFromHandCost(new CardSubtypePredicate(CardSubtype.VAMPIRE), "Vampire"), new PayManaCost("{1}")));
    }
}
