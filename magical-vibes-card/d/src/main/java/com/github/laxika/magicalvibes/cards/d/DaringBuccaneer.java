package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

@CardRegistration(set = "RIX", collectorNumber = "98")
public class DaringBuccaneer extends Card {

    public DaringBuccaneer() {
        addCastingCost(AnyOfCost.of(
                new RevealCardFromHandCost(new CardSubtypePredicate(CardSubtype.PIRATE), "Pirate"), new PayManaCost("{2}")));
    }
}
