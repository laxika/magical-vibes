package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

@CardRegistration(set = "LRW", collectorNumber = "245")
@CardRegistration(set = "DD1", collectorNumber = "19")
@CardRegistration(set = "EVG", collectorNumber = "19")
public class WrensRunVanquisher extends Card {

    public WrensRunVanquisher() {
        // As an additional cost to cast this spell, reveal an Elf card from your hand or pay {3}.
        // Deathtouch is intrinsic (auto-loaded from Scryfall keywords).
        addCastingCost(AnyOfCost.of(
                new RevealCardFromHandCost(new CardSubtypePredicate(CardSubtype.ELF), "Elf"), new PayManaCost("{3}")));
    }
}
