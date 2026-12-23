package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

@CardRegistration(set = "LRW", collectorNumber = "142")
public class SqueakingPieSneak extends Card {

    public SqueakingPieSneak() {
        // As an additional cost to cast this spell, reveal a Goblin card from your hand or pay {3}.
        // Fear is auto-loaded from Scryfall.
        addCastingCost(AnyOfCost.of(
                new RevealCardFromHandCost(new CardSubtypePredicate(CardSubtype.GOBLIN), "Goblin"), new PayManaCost("{3}")));
    }
}
