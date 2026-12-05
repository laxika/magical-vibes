package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyChangeCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithPermanentsPredicate;

@CardRegistration(set = "YMID", collectorNumber = "12")
public class AbsorbEnergy extends Card {

    public AbsorbEnergy() {
        addSpellEffect(new CounterSpellEffect());
        addSpellEffect(new PerpetuallyChangeCastCostEffect(Subjects.cardsInYourHand(
                new CardSharesCardTypeWithPermanentsPredicate(Subjects.targetSpell())), -1));
    }
}
