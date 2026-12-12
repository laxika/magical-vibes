package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;

import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "36")
public class PreciseRedaction extends Card {

    public PreciseRedaction() {
        target(new StackEntryPredicateTargetFilter(
                new StackEntryColorInPredicate(Set.of(CardColor.WHITE, CardColor.BLACK)),
                "Target spell must be white or black."
        )).addSpellEffect(new CounterSpellEffect());
    }
}
