package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

@CardRegistration(set = "LRW", collectorNumber = "165")
public class FlamekinBladewhirl extends Card {

    public FlamekinBladewhirl() {
        // As an additional cost to cast this spell, reveal an Elemental card from your hand or pay {3}.
        addCastingCost(AnyOfCost.of(
                new RevealCardFromHandCost(new CardSubtypePredicate(CardSubtype.ELEMENTAL), "Elemental"), new PayManaCost("{3}")));
    }
}
