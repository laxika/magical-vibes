package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.AlternativeCostForSpellsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "FRA", collectorNumber = "110")
public class Omnipresence extends Card {

    public Omnipresence() {
        // "You may cast spells with mana value less than or equal to the number of creatures you control
        // from your hand without paying their mana costs." — a {0} alternative cost for casts from hand,
        // capped by the controller's creature count.
        addStaticEffect(new AlternativeCostForSpellsEffect("{0}", null, null, false, true, false, false, false,
                null, null, new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER)));
    }
}
