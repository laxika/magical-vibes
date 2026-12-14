package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.LearnEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;

@CardRegistration(set = "STX", collectorNumber = "41")
public class DivideByZero extends Card {

    public DivideByZero() {
        target(1, 1)
                .addSpellEffect(ReturnToHandEffect.targetSpellOrPermanent(new PermanentMinManaValuePredicate(1),
                        new StackEntryNotPredicate(new StackEntryMaxManaValuePredicate(0))));

        addSpellEffect(new LearnEffect());
    }
}
