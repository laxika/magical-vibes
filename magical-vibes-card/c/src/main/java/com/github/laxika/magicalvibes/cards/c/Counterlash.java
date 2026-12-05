package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastAnySpellFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithPermanentsPredicate;

@CardRegistration(set = "DKA", collectorNumber = "33")
public class Counterlash extends Card {

    public Counterlash() {
        // "It" is the target spell as the counter step saw it; the cast is offered even when it can't be countered.
        addSpellEffect(new CounterSpellEffect());
        addSpellEffect(new MayCastAnySpellFromHandWithoutPayingManaCostEffect(
                new CardSharesCardTypeWithPermanentsPredicate(Subjects.targetSpell())));
    }
}
