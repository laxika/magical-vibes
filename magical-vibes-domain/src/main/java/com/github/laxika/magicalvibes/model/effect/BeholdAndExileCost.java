package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.Takes;

/**
 * Additional cast cost to choose a permanent of {@code subtype} you control or a matching card
 * from your hand, and exile the chosen object.
 */
public record BeholdAndExileCost(CardSubtype subtype) implements CostEffect {

    /** What is beheld: "a Goblin you control or a Goblin card in your hand". */
    public String phrase() {
        return BeholdCost.phrase(subtype);
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.permanentsOrHandCards(CostAction.BEHOLD,
                "Behold a " + subtype.name().toLowerCase(java.util.Locale.ROOT), 1, Takes.ONE);
    }
}
